#!/usr/bin/env python3
"""
Shared pure-Python DSP & foley synthesis engine for Shinobi Mod (Phase 4A).

Zero external pip dependencies: uses only Python stdlib (math, random, struct,
wave, io, shutil, subprocess) and encodes 44.1 kHz 16-bit mono PCM streams to
OGG Vorbis (quality ~0.5 / -q 5) via oggenc (with ffmpeg libvorbis fallback).

Design pillars:
  - Filtered noise layers (white, pink 1/f, brown 1/f^2) + static & swept biquad
    filters (lowpass, highpass, bandpass, peak, notch).
  - Physical modeling: Karplus-Strong waveguide & modal resonator banks for
    realistic metal (kunai, tanto, senbon, armor), wood (hyoshigi seal clack,
    mokuton), bone, and stone/earth impacts.
  - Deterministic granular micro-transient generator (sparks, fire crackles,
    water bubbles/droplets, gravel, bone snaps).
  - Clean early reflections + gentle damped room ambience (no sterile lab feel).
  - Equal-power overlap-add seamless loop builder for continuous jutsu loops.
  - Mastering chain: DC removal, zero-crossing-safe fades (>=3-5 ms), soft
    saturation, brickwall limiter capped strictly below -1.0 dBFS, and loudness
    hierarchy constants.
"""

from __future__ import annotations

import io
import math
import random
import shutil
import struct
import subprocess
import wave
from pathlib import Path
from typing import Callable, Sequence

SAMPLE_RATE = 44100
DEFAULT_OGG_QUALITY = 5  # ~0.50 Vorbis quality (nominal ~160 kbps mono, clean highs)

# Loudness hierarchy targets (with headroom for Vorbis lossy codec overshoot so
# every decoded .ogg remains strictly below -1.0 dBFS with zero clipping)
LEVEL_FREQUENT = -4.2   # seal_*, leap*, kunai_thud*, needle_hit*
LEVEL_LOOP = -4.8       # chidori_loop, rasengan_loop, sizzle
LEVEL_STANDARD = -3.2   # jutsu_cast, twin_tanto_*, water_bullet_*, clone_poof, etc.
LEVEL_ULTIMATE = -2.4   # kirin_strike, shinra_tensei, susanoo_activate, fireball_cast, boss roars


def db_to_lin(db: float) -> float:
    return math.pow(10.0, db / 20.0)


def clamp(x: float, lo: float = -1.0, hi: float = 1.0) -> float:
    return lo if x < lo else (hi if x > hi else x)


def lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def smoothstep(edge0: float, edge1: float, x: float) -> float:
    if edge1 <= edge0:
        return 1.0 if x >= edge1 else 0.0
    t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def env_ar(t: float, duration: float, attack: float, release_pow: float = 1.5) -> float:
    if t < 0.0 or t > duration:
        return 0.0
    if attack > 0.0 and t < attack:
        return t / attack
    rem = max(0.0, (duration - t) / max(1e-6, duration - attack))
    return rem ** release_pow


def env_adsr(
    t: float,
    duration: float,
    attack: float,
    decay: float,
    sustain: float,
    release: float,
) -> float:
    if t < 0.0 or t >= duration:
        return 0.0
    if t < attack and attack > 0.0:
        return t / attack
    t_rel_start = max(attack + decay, duration - release)
    if t < attack + decay and decay > 0.0:
        u = (t - attack) / decay
        return lerp(1.0, sustain, u)
    if t < t_rel_start:
        return sustain
    if release > 0.0:
        u = (t - t_rel_start) / max(1e-6, duration - t_rel_start)
        return sustain * max(0.0, 1.0 - u)
    return 0.0


def mix(*tracks: Sequence[float], weights: Sequence[float] | None = None) -> list[float]:
    if not tracks:
        return []
    n = max(len(tr) for tr in tracks)
    if weights is None:
        weights = [1.0] * len(tracks)
    out = [0.0] * n
    for tr, w in zip(tracks, weights):
        if w == 0.0:
            continue
        m = len(tr)
        for i in range(m):
            out[i] += tr[i] * w
    return out


# ---------------------------------------------------------------------------
# Noise generators (deterministic)
# ---------------------------------------------------------------------------

def white_noise(n: int, seed: int) -> list[float]:
    rng = random.Random(seed)
    return [rng.uniform(-1.0, 1.0) for _ in range(n)]


def pink_noise(n: int, seed: int) -> list[float]:
    """Paul Kellet's economical 1/f pink noise filter."""
    rng = random.Random(seed)
    b0 = b1 = b2 = b3 = b4 = b5 = b6 = 0.0
    out = [0.0] * n
    for i in range(n):
        w = rng.uniform(-1.0, 1.0)
        b0 = 0.99886 * b0 + w * 0.0555179
        b1 = 0.99332 * b1 + w * 0.0750759
        b2 = 0.96900 * b2 + w * 0.1538520
        b3 = 0.86650 * b3 + w * 0.3104856
        b4 = 0.55000 * b4 + w * 0.5329522
        b5 = -0.7616 * b5 - w * 0.0168980
        out[i] = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362) * 0.11
        b6 = w * 0.115926
    return out


def brown_noise(n: int, seed: int, leak: float = 0.994) -> list[float]:
    """Leaky-integrator 1/f^2 brown noise with automatic scale & DC control."""
    rng = random.Random(seed)
    y = 0.0
    out = [0.0] * n
    for i in range(n):
        y = y * leak + rng.uniform(-1.0, 1.0) * 0.09
        out[i] = y
    peak = max((abs(s) for s in out), default=1.0)
    if peak > 1e-6:
        inv = 0.85 / peak
        for i in range(n):
            out[i] *= inv
    return out


# ---------------------------------------------------------------------------
# Biquad filters (static & time-varying / swept)
# ---------------------------------------------------------------------------

def _biquad_coeffs(
    mode: str, freq_hz: float, q: float, gain_db: float = 0.0
) -> tuple[float, float, float, float, float]:
    f = clamp(freq_hz, 20.0, SAMPLE_RATE * 0.45)
    q_safe = max(0.25, q)
    w0 = 2.0 * math.pi * f / SAMPLE_RATE
    cos_w0 = math.cos(w0)
    sin_w0 = math.sin(w0)
    alpha = sin_w0 / (2.0 * q_safe)

    if mode == "lowpass":
        b0 = (1.0 - cos_w0) * 0.5
        b1 = 1.0 - cos_w0
        b2 = b0
        a0 = 1.0 + alpha
        a1 = -2.0 * cos_w0
        a2 = 1.0 - alpha
    elif mode == "highpass":
        b0 = (1.0 + cos_w0) * 0.5
        b1 = -(1.0 + cos_w0)
        b2 = b0
        a0 = 1.0 + alpha
        a1 = -2.0 * cos_w0
        a2 = 1.0 - alpha
    elif mode == "bandpass":
        b0 = alpha
        b1 = 0.0
        b2 = -alpha
        a0 = 1.0 + alpha
        a1 = -2.0 * cos_w0
        a2 = 1.0 - alpha
    elif mode == "notch":
        b0 = 1.0
        b1 = -2.0 * cos_w0
        b2 = 1.0
        a0 = 1.0 + alpha
        a1 = -2.0 * cos_w0
        a2 = 1.0 - alpha
    elif mode == "peak":
        a_amp = math.pow(10.0, gain_db / 40.0)
        b0 = 1.0 + alpha * a_amp
        b1 = -2.0 * cos_w0
        b2 = 1.0 - alpha * a_amp
        a0 = 1.0 + alpha / a_amp
        a1 = -2.0 * cos_w0
        a2 = 1.0 - alpha / a_amp
    else:
        raise ValueError(f"Unsupported biquad mode: {mode}")

    inv_a0 = 1.0 / a0
    return b0 * inv_a0, b1 * inv_a0, b2 * inv_a0, a1 * inv_a0, a2 * inv_a0


def biquad_filter(
    samples: Sequence[float],
    mode: str,
    freq_hz: float,
    q: float = 0.707,
    gain_db: float = 0.0,
) -> list[float]:
    b0, b1, b2, a1, a2 = _biquad_coeffs(mode, freq_hz, q, gain_db)
    x1 = x2 = y1 = y2 = 0.0
    out = [0.0] * len(samples)
    for i, x0 in enumerate(samples):
        y0 = b0 * x0 + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2, x1 = x1, x0
        y2, y1 = y1, y0
        out[i] = y0
    return out


def swept_biquad(
    samples: Sequence[float],
    mode: str,
    freq_fn: Callable[[float, float], float],
    q: float = 1.2,
    gain_db: float = 0.0,
    block_size: int = 16,
) -> list[float]:
    """
    Time-varying biquad filter. freq_fn(t_sec, u_norm) -> cutoff/center Hz.
    Recomputes coefficients every `block_size` samples for crisp speed and smooth sweeps.
    """
    n = len(samples)
    if n == 0:
        return []
    dur = n / SAMPLE_RATE
    x1 = x2 = y1 = y2 = 0.0
    out = [0.0] * n
    b0 = b1 = b2 = a1 = a2 = 0.0
    inv_dur = 1.0 / max(1e-9, dur)
    for i in range(n):
        if i % block_size == 0:
            t = i / SAMPLE_RATE
            u = t * inv_dur
            b0, b1, b2, a1, a2 = _biquad_coeffs(mode, freq_fn(t, u), q, gain_db)
        x0 = samples[i]
        y0 = b0 * x0 + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2, x1 = x1, x0
        y2, y1 = y1, y0
        out[i] = y0
    return out


def dc_block(samples: Sequence[float], r: float = 0.995) -> list[float]:
    out = [0.0] * len(samples)
    prev_x = 0.0
    prev_y = 0.0
    for i, x in enumerate(samples):
        y = x - prev_x + r * prev_y
        prev_x = x
        prev_y = y
        out[i] = y
    return out


# ---------------------------------------------------------------------------
# Physical modeling: Karplus-Strong & modal resonator bank
# ---------------------------------------------------------------------------

def karplus_strong(
    duration: float,
    freq_hz: float,
    damping: float = 0.992,
    brightness: float = 0.5,
    seed: int = 1,
    pluck_ms: float = 3.5,
) -> list[float]:
    """Simple Karplus-Strong waveguide for natural metallic/woody ringing decay."""
    n = max(1, int(SAMPLE_RATE * duration))
    period = max(2, int(round(SAMPLE_RATE / max(40.0, freq_hz))))
    rng = random.Random(seed)
    buf = [rng.uniform(-1.0, 1.0) for _ in range(period)]
    # Smooth initial exciter slightly according to brightness
    if brightness < 0.95:
        alpha = clamp(brightness, 0.05, 0.95)
        for i in range(1, period):
            buf[i] = buf[i - 1] * (1.0 - alpha) + buf[i] * alpha

    out = [0.0] * n
    idx = 0
    pluck_n = max(1, int(pluck_ms * 0.001 * SAMPLE_RATE))
    b1_weight = clamp(0.15 + 0.35 * brightness, 0.15, 0.5)
    b0_weight = 1.0 - b1_weight
    for i in range(n):
        cur = buf[idx]
        nxt = buf[(idx + 1) % period]
        new_val = damping * (cur * b0_weight + nxt * b1_weight)
        buf[idx] = new_val
        idx = (idx + 1) % period
        if i < pluck_n:
            cur *= i / pluck_n
        out[i] = cur
    return out


def modal_resonator(
    exciter: Sequence[float],
    modes: Sequence[tuple[float, float, float]],
) -> list[float]:
    """
    Excite a bank of damped sinusoidal modes: [(freq_hz, decay_rate_per_s, amp), ...].
    Implemented via 2nd-order complex resonator recurrence for genuine physical response
    to arbitrary impulse/noise/scrape exciters.
    """
    n = len(exciter)
    out = [0.0] * n
    dt = 1.0 / SAMPLE_RATE
    for freq_hz, decay_s, amp in modes:
        if freq_hz <= 15.0 or freq_hz >= SAMPLE_RATE * 0.46 or amp == 0.0:
            continue
        r = math.exp(-decay_s * dt)
        w = 2.0 * math.pi * freq_hz * dt
        a1 = -2.0 * r * math.cos(w)
        a2 = r * r
        gain = amp * math.sin(w) * (1.0 - r * 0.5) * 2.0
        y1 = y2 = 0.0
        for i in range(n):
            y0 = gain * exciter[i] - a1 * y1 - a2 * y2
            y2, y1 = y1, y0
            out[i] += y0
    return out


# ---------------------------------------------------------------------------
# Granular micro-transient generator
# ---------------------------------------------------------------------------

def granular_bursts(
    n: int,
    count: int,
    seed: int,
    freq_range: tuple[float, float] = (1400.0, 5200.0),
    decay_range: tuple[float, float] = (180.0, 620.0),
    amp_range: tuple[float, float] = (0.3, 1.0),
    max_grain_s: float = 0.018,
    pitch_bend_range: tuple[float, float] = (0.0, 0.0),
    env_fn: Callable[[float], float] | None = None,
) -> list[float]:
    """
    Deterministic micro-grain synthesizer for electric sparks, fire crackles,
    water droplets/bubbles, gravel chips, and bone snaps.
    """
    rng = random.Random(seed)
    out = [0.0] * n
    max_grain = max(16, int(max_grain_s * SAMPLE_RATE))
    for _ in range(count):
        if n <= 32:
            break
        pos = rng.randint(0, n - 16)
        u_pos = pos / max(1, n)
        if env_fn is not None:
            prob = env_fn(u_pos)
            if prob <= 0.01 or rng.random() > min(1.0, prob * 1.15):
                continue
            amp_scale = prob
        else:
            amp_scale = 1.0

        f0 = rng.uniform(freq_range[0], freq_range[1])
        bend = rng.uniform(pitch_bend_range[0], pitch_bend_range[1])
        decay = rng.uniform(decay_range[0], decay_range[1])
        amp = rng.uniform(amp_range[0], amp_range[1]) * amp_scale
        glen = min(max_grain, n - pos)
        ph = rng.uniform(0.0, math.pi * 2.0)
        atk_n = min(glen, rng.randint(4, 18))

        for k in range(glen):
            tk = k / SAMPLE_RATE
            f = max(40.0, min(SAMPLE_RATE * 0.44, f0 * (1.0 + bend * tk)))
            ph += 2.0 * math.pi * f / SAMPLE_RATE
            atk = (k / atk_n) if k < atk_n else 1.0
            out[pos + k] += amp * atk * math.exp(-decay * tk) * math.sin(ph)
    return out


# ---------------------------------------------------------------------------
# Early reflections & subtle room ambience
# ---------------------------------------------------------------------------

def early_reflections(
    samples: Sequence[float],
    taps_ms_gain: Sequence[tuple[float, float]] = (
        (11.0, 0.24),
        (23.0, 0.18),
        (41.0, 0.13),
        (67.0, 0.09),
        (97.0, 0.06),
    ),
    feedback: float = 0.22,
    damp_hz: float = 3400.0,
) -> list[float]:
    """Subtle damped early-reflection diffuser to eliminate dry lab-tone feel."""
    n = len(samples)
    wet_acc = [0.0] * n
    for delay_ms, gain in taps_ms_gain:
        d = int(delay_ms * 0.001 * SAMPLE_RATE)
        if d <= 0 or d >= n:
            continue
        prev = 0.0
        for i in range(d, n):
            v = samples[i - d] * gain + prev * feedback
            prev = v
            wet_acc[i] += v
    wet_lp = biquad_filter(wet_acc, "lowpass", damp_hz, q=0.707)
    return [samples[i] + wet_lp[i] * 0.62 for i in range(n)]


# ---------------------------------------------------------------------------
# Seamless looping & mastering
# ---------------------------------------------------------------------------

def make_seamless_loop(samples: Sequence[float], crossfade_s: float = 0.22) -> list[float]:
    """
    Equal-power overlap-add crossfade producing a click-free continuous loop.
    Output length is len(samples) - crossfade_samples.
    """
    n = len(samples)
    xf = min(n // 3, max(64, int(crossfade_s * SAMPLE_RATE)))
    body_len = n - xf
    out = [0.0] * body_len
    for i in range(xf):
        theta = (i / xf) * (math.pi * 0.5)
        # Head fades in while tail fades out (equal power)
        out[i] = samples[i] * math.sin(theta) + samples[body_len + i] * math.cos(theta)
    for i in range(xf, body_len):
        out[i] = samples[i]
    # Smooth any remaining high-frequency residual right at the wrap boundary
    if out:
        seam = 0.5 * (out[0] + out[-1])
        edge_n = min(16, body_len // 8)
        for i in range(edge_n):
            w = 1.0 - (i / edge_n)
            out[i] = lerp(out[i], seam, w * 0.85)
            out[body_len - 1 - i] = lerp(out[body_len - 1 - i], seam, w * 0.85)
    return out


def apply_fades(
    samples: Sequence[float],
    fade_in_s: float = 0.004,
    fade_out_s: float = 0.025,
) -> list[float]:
    """Raised-cosine (half-Hann) fade-in and fade-out guaranteed >= 3 ms for zero clicks."""
    n = len(samples)
    out = list(samples)
    fi = min(n // 2, max(1, int(fade_in_s * SAMPLE_RATE)))
    fo = min(n // 2, max(1, int(fade_out_s * SAMPLE_RATE)))
    for i in range(fi):
        out[i] *= 0.5 * (1.0 - math.cos(math.pi * i / fi))
    for i in range(fo):
        idx = n - 1 - i
        out[idx] *= 0.5 * (1.0 - math.cos(math.pi * i / fo))
    if out:
        out[0] = 0.0
        out[-1] = 0.0
    return out


def soft_saturate(samples: Sequence[float], drive: float = 1.18) -> list[float]:
    if drive <= 0.0:
        return list(samples)
    norm = 1.0 / math.tanh(drive) if drive > 0.25 else 1.0
    return [math.tanh(s * drive) * norm for s in samples]


def brickwall_limit(samples: Sequence[float], ceiling_db: float = -2.3) -> list[float]:
    """Soft-knee brickwall ceiling keeping absolute sample peaks strictly below -1.0 dBFS after Vorbis decode."""
    ceiling = db_to_lin(ceiling_db)
    knee = ceiling * 0.88
    out = [0.0] * len(samples)
    for i, s in enumerate(samples):
        a = abs(s)
        if a <= knee:
            out[i] = s
        else:
            over = a - knee
            span = max(1e-6, ceiling - knee)
            limited = knee + span * math.tanh(over / span)
            out[i] = math.copysign(min(ceiling, limited), s)
    return out


def master_sound(
    samples: Sequence[float],
    target_peak_db: float = LEVEL_STANDARD,
    drive: float = 1.18,
    fade_in_s: float = 0.004,
    fade_out_s: float = 0.025,
    is_loop: bool = False,
) -> list[float]:
    """Full mastering pass: DC removal, soft saturation, peak target, brickwall limiter, fades."""
    cleaned = dc_block(samples)
    sat = soft_saturate(cleaned, drive)
    peak = max((abs(s) for s in sat), default=0.0)
    target_lin = min(db_to_lin(target_peak_db), db_to_lin(-2.3))
    if peak > 1e-6:
        gain = target_lin / peak
        scaled = [s * gain for s in sat]
    else:
        scaled = sat
    limited = brickwall_limit(scaled, ceiling_db=-2.3)
    if is_loop:
        return limited
    return apply_fades(limited, fade_in_s=fade_in_s, fade_out_s=fade_out_s)


# ---------------------------------------------------------------------------
# OGG Vorbis encoding
# ---------------------------------------------------------------------------

def _find_encoder() -> tuple[str, str]:
    oggenc = shutil.which("oggenc")
    if oggenc:
        return ("oggenc", oggenc)
    ffmpeg = shutil.which("ffmpeg")
    if ffmpeg:
        return ("ffmpeg", ffmpeg)
    raise RuntimeError("Neither 'oggenc' nor 'ffmpeg' found in PATH. Install vorbis-tools or ffmpeg.")


def encode_ogg(
    samples: Sequence[float],
    out_path: Path,
    quality: int = DEFAULT_OGG_QUALITY,
) -> None:
    """Encode float [-1, 1] mono samples to 44.1 kHz OGG Vorbis."""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    pcm = bytearray(len(samples) * 2)
    for i, s in enumerate(samples):
        struct.pack_into("<h", pcm, i * 2, int(clamp(s, -1.0, 1.0) * 32767.0))

    wav_buf = io.BytesIO()
    with wave.open(wav_buf, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(pcm)

    kind, exe = _find_encoder()
    if kind == "oggenc":
        cmd = [exe, "-Q", "-q", str(quality), "-o", str(out_path), "-"]
    else:
        cmd = [
            exe,
            "-y",
            "-loglevel",
            "error",
            "-i",
            "pipe:0",
            "-ac",
            "1",
            "-ar",
            str(SAMPLE_RATE),
            "-c:a",
            "libvorbis",
            "-q:a",
            str(quality),
            str(out_path),
        ]

    proc = subprocess.run(cmd, input=wav_buf.getvalue(), capture_output=True, check=False)
    if proc.returncode != 0:
        raise RuntimeError(
            f"{kind} failed for {out_path} (rc={proc.returncode}): "
            f"{proc.stderr.decode('utf-8', errors='replace')}"
        )

    data = out_path.read_bytes()
    if len(data) < 64 or not data.startswith(b"OggS"):
        raise RuntimeError(f"Generated invalid OGG Vorbis file: {out_path}")

    oggdec = shutil.which("oggdec")
    if oggdec:
        cur_samples = list(samples)
        for _ in range(3):
            dec = subprocess.run([oggdec, "-Q", "-o", "-", str(out_path)], capture_output=True, check=False)
            if dec.returncode != 0:
                break
            with wave.open(io.BytesIO(dec.stdout), "rb") as wf:
                raw = wf.readframes(wf.getnframes())
            if not raw:
                break
            dec_peak = max((abs(s) for (s,) in struct.iter_unpack("<h", raw)), default=0) / 32768.0
            dec_db = 20.0 * math.log10(max(dec_peak, 1e-9))
            if dec_db <= -1.05:
                break
            trim_db = (-1.35 - dec_db)
            scale = db_to_lin(trim_db)
            cur_samples = [s * scale for s in cur_samples]
            pcm = bytearray(len(cur_samples) * 2)
            for i, s in enumerate(cur_samples):
                struct.pack_into("<h", pcm, i * 2, int(clamp(s, -1.0, 1.0) * 32767.0))
            wav_buf = io.BytesIO()
            with wave.open(wav_buf, "wb") as wf:
                wf.setnchannels(1)
                wf.setsampwidth(2)
                wf.setframerate(SAMPLE_RATE)
                wf.writeframes(pcm)
            proc = subprocess.run(cmd, input=wav_buf.getvalue(), capture_output=True, check=False)
            if proc.returncode != 0:
                raise RuntimeError(f"{kind} failed during true-peak trim for {out_path}")

