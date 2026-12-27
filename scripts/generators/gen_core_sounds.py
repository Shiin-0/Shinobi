#!/usr/bin/env python3
"""
Clean-room procedural DSP & foley synthesizer for Shinobi's 39 core, jutsu,
and weapon sound effects (Phase 4A — Anime-Authentic & Realistic Foley).

Uses scripts/generators/sound_dsp.py (zero pip dependencies) to synthesize 44.1 kHz
16-bit mono PCM and encode to OGG Vorbis (-q 5).

Outputs (39 files):
  abilities/ (2):  leap, leap2
  weapons/  (10):  kunai_thud, kunai_thud2, needle_hit, needle_hit2, sizzle,
                   twin_tanto_draw, twin_tanto_draw2, twin_tanto_sheathe,
                   twin_tanto_sheathe2, flash_bomb_detonate
  jutsu/    (27):  seal_a, seal_b, seal_c, jutsu_cast,
                   chidori, chidori_loop, rasengan, rasengan_loop, clone_poof,
                   sharingan_activate, shinra_tensei, fireball_cast,
                   amaterasu_ignite, kirin_strike, water_bullet_cast,
                   water_bullet_impact, summon_contract, kaiten_spin,
                   mud_wall_rise, wood_emerge, wood_prison_erupt,
                   susanoo_activate, susanoo_armor, byakugo_activate,
                   shadow_strangle, bone_dance_erupt, bone_shrapnel
"""

from __future__ import annotations

import hashlib
import math
import random
import sys
from pathlib import Path

from sound_dsp import (
    LEVEL_FREQUENT,
    LEVEL_LOOP,
    LEVEL_STANDARD,
    LEVEL_ULTIMATE,
    SAMPLE_RATE,
    biquad_filter,
    brown_noise,
    early_reflections,
    encode_ogg,
    env_ar,
    granular_bursts,
    karplus_strong,
    make_seamless_loop,
    master_sound,
    mix,
    modal_resonator,
    pink_noise,
    smoothstep,
    swept_biquad,
    white_noise,
)

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
SOUNDS_ROOT = REPO_ROOT / "src/main/resources/assets/shinobi/sounds"


# ---------------------------------------------------------------------------
# 1. HAND SEALS & SHINOBI MOVEMENT
# ---------------------------------------------------------------------------

def synth_hand_seal(seed: int, duration: float, wood_hz: float, slap_hz: float) -> list[float]:
    """
    Iconic Naruto hand-seal clack:
      - 2.5 ms ultra-crisp palm/finger interlock snap
      - Japanese hyoshigi wooden clapper modal resonance (3 distinct pitches across a/b/c)
      - Short cloth/sleeve air whip
    """
    n = int(SAMPLE_RATE * duration)
    w = white_noise(n, seed)
    p = pink_noise(n, seed + 10)

    # Sharp 2.5 ms transient exciter for the hyoshigi modal body
    exciter = [0.0] * n
    for i in range(min(n, int(0.012 * SAMPLE_RATE))):
        t = i / SAMPLE_RATE
        exciter[i] = (w[i] * 0.78 + p[i] * 0.45) * math.exp(-t * 460.0)
    # Tight palm slap double-micro-transient (fingers snapping 2.2 ms after palms meet)
    offset = int(0.0022 * SAMPLE_RATE)
    for i in range(offset, min(n, offset + int(0.007 * SAMPLE_RATE))):
        t = (i - offset) / SAMPLE_RATE
        exciter[i] += w[i] * 0.42 * math.exp(-t * 620.0)

    hyoshigi = modal_resonator(
        exciter,
        [
            (wood_hz, 52.0, 0.95),
            (wood_hz * 1.62, 68.0, 0.56),
            (wood_hz * 2.48, 92.0, 0.34),
            (wood_hz * 3.71, 130.0, 0.16),
        ],
    )
    palm_snap = biquad_filter(exciter, "bandpass", slap_hz, q=1.8)
    cloth_raw = [p[i] * env_ar(i / SAMPLE_RATE, duration, 0.006, 2.8) for i in range(n)]
    cloth = biquad_filter(cloth_raw, "bandpass", slap_hz * 1.45, q=1.1)

    body = mix(hyoshigi, palm_snap, cloth, weights=[1.15, 0.95, 0.38])
    room = early_reflections(body, [(8.0, 0.16), (17.0, 0.09)], feedback=0.14, damp_hz=4200.0)
    return master_sound(room, target_peak_db=LEVEL_FREQUENT, drive=1.22, fade_in_s=0.003, fade_out_s=0.014)


def synth_leap(seed: int, duration: float, peak_hz: float, base_pitch: float) -> list[float]:
    """
    Shunshin / ninja leap:
      - Fast Doppler air-cutting whoosh (swept bandpass up-then-down)
      - Foot/leaf push-off transient
      - Instantaneous air-pressure vacuum pop
    """
    n = int(SAMPLE_RATE * duration)
    p = pink_noise(n, seed)
    w = white_noise(n, seed + 1)

    whoosh_mid = swept_biquad(
        p, "bandpass", lambda t, u: peak_hz * (0.45 + 1.35 * math.sin(math.pi * min(1.0, u * 1.25))), q=1.35
    )
    whoosh_hi = swept_biquad(
        w, "bandpass", lambda t, u: peak_hz * (2.6 - 1.5 * u), q=2.1
    )
    rustle = biquad_filter(w, "highpass", 2800.0, q=0.7)

    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        u = t / duration
        air_env = (min(1.0, u / 0.11) ** 1.3) * math.exp(-3.9 * max(0.0, u - 0.10))
        leaf_env = math.exp(-t * 28.0) * (1.0 - math.exp(-t * 400.0))
        f_push = base_pitch * math.exp(-8.5 * t) + 48.0
        ph += 2.0 * math.pi * f_push / SAMPLE_RATE
        push = math.sin(ph) * math.exp(-19.0 * t) * 0.58
        out[i] = (whoosh_mid[i] * 1.45 + whoosh_hi[i] * 0.62) * air_env + rustle[i] * leaf_env * 0.28 + push

    room = early_reflections(out, [(12.0, 0.16), (27.0, 0.10)], feedback=0.14, damp_hz=3600.0)
    return master_sound(room, target_peak_db=LEVEL_FREQUENT, drive=1.24, fade_in_s=0.004, fade_out_s=0.032)


def synth_jutsu_cast(seed: int = 404) -> list[float]:
    """Clean chakra condensation -> crisp wind release + subtle resonant bell fifth."""
    dur = 0.85
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    w = white_noise(n, seed + 1)

    air = swept_biquad(p, "bandpass", lambda t, u: 600.0 + 2200.0 * smoothstep(0.0, 0.22, u) * math.exp(-1.6 * max(0.0, u - 0.22)), q=1.5)
    shimmer_exc = [w[i] * math.exp(-max(0.0, i / SAMPLE_RATE - 0.12) * 14.0) if i / SAMPLE_RATE >= 0.10 else 0.0 for i in range(n)]
    chime = modal_resonator(
        shimmer_exc,
        [(587.33, 5.2, 0.22), (880.0, 6.4, 0.18), (1174.66, 8.0, 0.10)],
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        if t < 0.13:
            u = t / 0.13
            f = 180.0 + 480.0 * (u * u)
            ph += 2.0 * math.pi * f / SAMPLE_RATE
            out[i] = (air[i] * 0.65 + math.sin(ph) * 0.18) * (u * u)
        else:
            tr = t - 0.13
            f = 155.0 * math.exp(-6.5 * tr) + 52.0
            ph += 2.0 * math.pi * f / SAMPLE_RATE
            sub = math.sin(ph) * math.exp(-5.0 * tr) * 0.72
            out[i] = sub + air[i] * math.exp(-3.4 * tr) * 1.15 + chime[i] * 0.85

    room = early_reflections(out, [(16.0, 0.22), (34.0, 0.14), (62.0, 0.08)], feedback=0.20, damp_hz=3800.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.2, fade_in_s=0.005, fade_out_s=0.05)


# ---------------------------------------------------------------------------
# 2. ICONIC ELEMENTAL & DOUTJUTSU AUDIO
# ---------------------------------------------------------------------------

def _chirp_layer(n: int, seed: int, count: int, env_fn=None) -> list[float]:
    """'Thousand Birds' rapid overlapping 1.8-5.2 kHz pitch-bent lightning chirps."""
    rng = random.Random(seed)
    out = [0.0] * n
    for _ in range(count):
        pos = rng.randint(0, max(1, n - int(0.05 * SAMPLE_RATE)))
        u_pos = pos / max(1, n)
        if env_fn is not None and rng.random() > env_fn(u_pos):
            continue
        f_start = rng.uniform(2100.0, 4900.0)
        # Iconic quick up-down or sharp descending bird-like chirp contour
        direction = rng.choice([-1.0, 1.0, -1.0])
        span = rng.uniform(600.0, 1900.0) * direction
        dur_s = rng.uniform(0.018, 0.058)
        glen = min(n - pos, int(dur_s * SAMPLE_RATE))
        amp = rng.uniform(0.18, 0.55)
        ph = rng.uniform(0.0, math.pi * 2.0)
        for k in range(glen):
            u = k / max(1, glen)
            tk = k / SAMPLE_RATE
            f = max(900.0, min(7200.0, f_start + span * math.sin(math.pi * min(1.0, u * 1.1))))
            ph += 2.0 * math.pi * f / SAMPLE_RATE
            # Slight FM grit so it reads as electric plasma bird-screech, not a pure sine tweet
            fm = 0.35 * math.sin(ph * 2.71)
            env = math.sin(math.pi * u) ** 0.75 * math.exp(-tk * 18.0)
            out[pos + k] += amp * env * math.sin(ph + fm)
    return out


def synth_chidori_loop(seed: int = 801) -> list[float]:
    """Seamless 'Thousand Birds' lightning loop — zero harsh static buzz."""
    dur = 2.02  # after 0.22s crossfade -> 1.80s seamless loop
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    b = brown_noise(n, seed + 1)

    chirps = _chirp_layer(n, seed + 2, count=95)
    arcs = granular_bursts(
        n, count=140, seed=seed + 3,
        freq_range=(2400.0, 6800.0), decay_range=(320.0, 820.0),
        amp_range=(0.22, 0.72), max_grain_s=0.012, pitch_bend_range=(-2800.0, 1800.0),
    )
    arc_air = biquad_filter(w, "bandpass", 3900.0, q=1.8)
    hum_bed = biquad_filter(b, "bandpass", 170.0, q=2.2)

    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f_hum = 152.0 + 18.0 * math.sin(2.0 * math.pi * 3.1 * t) + 12.0 * math.sin(2.0 * math.pi * 7.3 * t)
        ph += 2.0 * math.pi * f_hum / SAMPLE_RATE
        hum = (0.42 * math.sin(ph) + 0.16 * math.sin(ph * 2.0) + hum_bed[i] * 0.65)
        jitter = 0.62 + 0.38 * math.sin(2.0 * math.pi * 13.0 * t + 0.8 * math.sin(2.0 * math.pi * 4.2 * t))
        out[i] = hum * 0.55 + chirps[i] * 0.72 + arcs[i] * 0.65 + arc_air[i] * jitter * 0.24

    loop = make_seamless_loop(out, crossfade_s=0.22)
    return master_sound(loop, target_peak_db=LEVEL_LOOP, drive=1.22, is_loop=True)


def synth_chidori_burst(seed: int = 802) -> list[float]:
    """One-shot Chidori activation burst."""
    dur = 0.92
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    chirps = _chirp_layer(n, seed + 1, count=46, env_fn=lambda u: math.exp(-u * 1.4))
    arcs = granular_bursts(
        n, count=72, seed=seed + 2,
        freq_range=(2200.0, 6900.0), decay_range=(240.0, 720.0),
        amp_range=(0.25, 0.85), max_grain_s=0.015, pitch_bend_range=(-3500.0, 2200.0),
        env_fn=lambda u: math.exp(-u * 1.6),
    )
    snap = biquad_filter(w, "bandpass", 3600.0, q=1.5)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 210.0 * math.exp(-4.5 * t) + 125.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        env = env_ar(t, dur, 0.015, 1.55)
        out[i] = env * (math.sin(ph) * 0.42 + snap[i] * 0.35 * math.exp(-t * 4.0)) + chirps[i] * 0.88 + arcs[i] * 0.78

    room = early_reflections(out, [(14.0, 0.22), (31.0, 0.14)], feedback=0.18, damp_hz=4800.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.28, fade_in_s=0.004, fade_out_s=0.045)


def synth_rasengan_loop(seed: int = 811) -> list[float]:
    """Seamless compressed wind-turbine vortex loop (9-13 Hz spinning modulation)."""
    dur = 2.02  # -> 1.80s seamless loop
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    b = brown_noise(n, seed + 1)

    vortex_a = swept_biquad(p, "bandpass", lambda t, u: 920.0 + 480.0 * math.sin(2.0 * math.pi * 10.5 * t), q=2.1)
    vortex_b = swept_biquad(p, "bandpass", lambda t, u: 1650.0 + 620.0 * math.sin(2.0 * math.pi * 12.2 * t + 1.9), q=2.6)
    core_air = biquad_filter(b, "bandpass", 155.0, q=1.5)

    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        spin = 0.72 + 0.28 * math.sin(2.0 * math.pi * 11.0 * t)
        f_core = 132.0 + 24.0 * math.sin(2.0 * math.pi * 10.5 * t)
        ph += 2.0 * math.pi * f_core / SAMPLE_RATE
        core = math.sin(ph) * 0.45 + math.sin(ph * 1.5) * 0.16 + core_air[i] * 0.75
        out[i] = core * 0.62 + (vortex_a[i] * 1.15 + vortex_b[i] * 0.75) * spin

    loop = make_seamless_loop(out, crossfade_s=0.22)
    return master_sound(loop, target_peak_db=LEVEL_LOOP, drive=1.18, is_loop=True)


def synth_rasengan_burst(seed: int = 812) -> list[float]:
    """One-shot Rasengan spin-up vortex."""
    dur = 0.90
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    vortex = swept_biquad(p, "bandpass", lambda t, u: 520.0 + 1850.0 * (u ** 0.7) + 340.0 * math.sin(2.0 * math.pi * 12.0 * t), q=2.0)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        u = t / dur
        env = env_ar(t, dur, 0.04, 1.45)
        f = 95.0 + 85.0 * smoothstep(0.0, 0.35, u)
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        spin = 0.75 + 0.25 * math.sin(2.0 * math.pi * (9.0 + 6.0 * u) * t)
        out[i] = env * (vortex[i] * 1.35 * spin + math.sin(ph) * 0.48)
    room = early_reflections(out, [(16.0, 0.2), (35.0, 0.12)], feedback=0.18, damp_hz=3600.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.22, fade_in_s=0.006, fade_out_s=0.05)


def synth_sharingan_activate(seed: int = 821) -> list[float]:
    """
    Iconic Dojutsu awakening ('vwoom-ting!'):
      - Soft, deep 65-95 Hz focus pulse
      - Tension pitch rise into crystalline metallic modal shimmer
    """
    dur = 0.78
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    exc = [0.0] * n
    strike_i = int(0.095 * SAMPLE_RATE)
    for i in range(strike_i, min(n, strike_i + int(0.015 * SAMPLE_RATE))):
        t = (i - strike_i) / SAMPLE_RATE
        exc[i] = w[i] * math.exp(-t * 320.0)

    # Crystalline red-eye harmonic sparkle (clean, cinematic, never piercing)
    crystal = modal_resonator(
        exc,
        [
            (1046.5, 4.4, 0.55),   # C6
            (1567.98, 5.2, 0.42),  # G6
            (2093.0, 6.8, 0.28),   # C7
            (2489.0, 8.2, 0.18),   # Eb7 subtle mystic minor edge
        ],
    )
    air_pull = swept_biquad(
        pink_noise(n, seed + 1), "bandpass", lambda t, u: 320.0 + 1700.0 * smoothstep(0.0, 0.18, u), q=2.2
    )
    out = [0.0] * n
    ph_sub = ph_rise = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        if t < 0.10:
            u = t / 0.10
            f_r = 160.0 + 540.0 * (u * u)
            ph_rise += 2.0 * math.pi * f_r / SAMPLE_RATE
            rise = (math.sin(ph_rise) * 0.24 + air_pull[i] * 0.55) * u
            out[i] = rise
        else:
            tr = t - 0.10
            f_s = 96.0 * math.exp(-4.2 * tr) + 64.0
            ph_sub += 2.0 * math.pi * f_s / SAMPLE_RATE
            focus_thump = math.sin(ph_sub) * math.exp(-5.8 * tr) * 0.85
            out[i] = focus_thump + crystal[i] * 1.15 + air_pull[i] * math.exp(-4.5 * tr) * 0.28

    room = early_reflections(out, [(18.0, 0.26), (43.0, 0.18), (83.0, 0.11)], feedback=0.26, damp_hz=4500.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.16, fade_in_s=0.005, fade_out_s=0.06)


def synth_shinra_tensei(seed: int = 831) -> list[float]:
    """
    Gravity repulsion:
      - Stage 1 (0-80 ms): reverse-envelope vacuum / sound-suck inward
      - Stage 2 (80 ms+): colossal 115 -> 35 Hz bass drop + pressurized air blast + metallic tail
    """
    dur = 1.60
    n = int(SAMPLE_RATE * dur)
    split = int(0.082 * SAMPLE_RATE)
    p = pink_noise(n, seed)
    b = brown_noise(n, seed + 1)

    suck_air = swept_biquad(p, "bandpass", lambda t, u: 1900.0 * math.exp(-18.0 * t) + 180.0, q=1.5)
    blast_air = swept_biquad(p, "lowpass", lambda t, u: 4200.0 * math.exp(-2.8 * max(0.0, t - 0.08)) + 260.0, q=0.9)
    ring_exc = [0.0] * n
    for i in range(split, min(n, split + int(0.02 * SAMPLE_RATE))):
        ring_exc[i] = p[i] * math.exp(-(i - split) / SAMPLE_RATE * 200.0)
    metal_tail = modal_resonator(ring_exc, [(245.0, 3.2, 0.35), (412.0, 4.1, 0.25), (692.0, 5.4, 0.18)])

    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        if i < split:
            u = i / split
            # Reverse-envelope suction
            out[i] = (suck_air[i] * 1.1 + b[i] * 0.45) * (u ** 2.2)
        else:
            tr = t - 0.082
            f = 115.0 * math.exp(-3.1 * tr) + 34.0
            ph += 2.0 * math.pi * f / SAMPLE_RATE
            drop = math.sin(ph) * math.exp(-2.3 * tr) * 1.05
            blast = (blast_air[i] * 1.25 + b[i] * 0.55) * math.exp(-2.9 * tr)
            out[i] = drop + blast + metal_tail[i] * 0.85

    room = early_reflections(out, [(24.0, 0.30), (57.0, 0.22), (109.0, 0.14), (179.0, 0.08)], feedback=0.28, damp_hz=2800.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.35, fade_in_s=0.005, fade_out_s=0.10)


def synth_fireball_cast(seed: int = 841) -> list[float]:
    """Katon: short inhale -> roaring flame eruption + granular embers + deep sub punch."""
    dur = 1.28
    n = int(SAMPLE_RATE * dur)
    b = brown_noise(n, seed)
    p = pink_noise(n, seed + 1)

    inhale = swept_biquad(p, "bandpass", lambda t, u: 450.0 + 950.0 * min(1.0, t / 0.13), q=1.8)
    roar = swept_biquad(b, "lowpass", lambda t, u: 1650.0 * math.exp(-2.1 * max(0.0, t - 0.12)) + 240.0, q=0.95)
    body = swept_biquad(p, "bandpass", lambda t, u: 580.0 * math.exp(-1.5 * max(0.0, t - 0.12)) + 160.0, q=0.9)
    crackles = granular_bursts(
        n, count=95, seed=seed + 2,
        freq_range=(1200.0, 4800.0), decay_range=(210.0, 580.0),
        amp_range=(0.20, 0.65), max_grain_s=0.012,
        env_fn=lambda u: 0.0 if u < 0.09 else math.exp(-2.2 * (u - 0.09)),
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        if t < 0.12:
            u = t / 0.12
            out[i] = inhale[i] * 0.72 * (u ** 1.6)
        else:
            tr = t - 0.12
            f = 138.0 * math.exp(-5.0 * tr) + 42.0
            ph += 2.0 * math.pi * f / SAMPLE_RATE
            sub = math.sin(ph) * math.exp(-3.4 * tr) * 0.85
            env = (min(1.0, tr / 0.035) ** 0.7) * math.exp(-2.4 * tr)
            out[i] = sub + (roar[i] * 1.55 + body[i] * 0.95) * env + crackles[i] * 0.52

    room = early_reflections(out, [(19.0, 0.25), (47.0, 0.16), (93.0, 0.10)], feedback=0.22, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.34, fade_in_s=0.005, fade_out_s=0.08)


def synth_amaterasu_ignite(seed: int = 851) -> list[float]:
    """Ominous air-tear focus snap -> heavy dark black-flame sizzle & resonant undertone."""
    dur = 1.32
    n = int(SAMPLE_RATE * dur)
    b = brown_noise(n, seed)
    p = pink_noise(n, seed + 1)

    dark_burn = biquad_filter(b, "bandpass", 310.0, q=1.1)
    sizzle = swept_biquad(p, "bandpass", lambda t, u: 2400.0 * math.exp(-1.4 * u) + 850.0, q=1.6)
    crackle = granular_bursts(
        n, count=115, seed=seed + 2,
        freq_range=(950.0, 3800.0), decay_range=(180.0, 520.0),
        amp_range=(0.24, 0.72), max_grain_s=0.015,
        env_fn=lambda u: math.exp(-1.4 * u),
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 108.0 * math.exp(-2.8 * t) + 46.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        tear = math.exp(-t * 14.0) * (p[i] * 1.4 + math.sin(ph * 2.0) * 0.45)
        drone = math.sin(ph + 0.35 * math.sin(ph * 1.5)) * env_ar(t, dur, 0.025, 1.5) * 0.62
        burn = (dark_burn[i] * 1.35 + sizzle[i] * 0.55) * env_ar(t, dur, 0.03, 1.4)
        out[i] = tear * 0.75 + drone + burn + crackle[i] * 0.55

    room = early_reflections(out, [(23.0, 0.28), (59.0, 0.20), (117.0, 0.12)], feedback=0.28, damp_hz=2400.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.32, fade_in_s=0.004, fade_out_s=0.09)


def synth_kirin_strike(seed: int = 861) -> list[float]:
    """High-voltage arc snap -> ground-shaking multi-layer thunder crack & rolling dragon sub."""
    dur = 2.05
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    b = brown_noise(n, seed + 1)
    p = pink_noise(n, seed + 2)

    crack = swept_biquad(w, "bandpass", lambda t, u: 4800.0 * math.exp(-9.0 * t) + 420.0, q=1.1)
    thunder_roll = biquad_filter(b, "lowpass", 240.0, q=0.8)
    dragon_wind = swept_biquad(p, "bandpass", lambda t, u: 740.0 + 380.0 * math.sin(2.0 * math.pi * 3.1 * t), q=2.2)
    arcs = granular_bursts(
        n, count=110, seed=seed + 3,
        freq_range=(1800.0, 6200.0), decay_range=(180.0, 600.0),
        amp_range=(0.25, 0.85), max_grain_s=0.014,
        env_fn=lambda u: math.exp(-3.2 * u),
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 132.0 * math.exp(-3.6 * t) + 36.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        roll_mod = 0.65 + 0.35 * math.sin(2.0 * math.pi * 4.2 * t + 1.2 * math.sin(2.0 * math.pi * 1.9 * t))
        if t < 0.045:
            out[i] = (crack[i] * 1.3 + arcs[i] * 0.9) * (t / 0.045)
        else:
            tr = t - 0.045
            sub = math.sin(ph) * math.exp(-1.9 * tr) * 1.0
            bolt = crack[i] * math.exp(-6.5 * tr) * 1.25
            roll = thunder_roll[i] * math.exp(-1.35 * tr) * roll_mod * 1.65
            wind = dragon_wind[i] * math.exp(-1.8 * tr) * 0.36
            out[i] = sub + bolt + roll + wind + arcs[i] * 0.45

    room = early_reflections(out, [(29.0, 0.32), (67.0, 0.24), (131.0, 0.16), (211.0, 0.10)], feedback=0.30, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.38, fade_in_s=0.004, fade_out_s=0.12)


def synth_water_bullet_cast(seed: int = 871) -> list[float]:
    """High-pressure Suiton water jet launch + granular foam/bubbles + launch thump."""
    dur = 0.86
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    w = white_noise(n, seed + 1)

    jet = swept_biquad(
        p, "bandpass",
        lambda t, u: 520.0 + 1750.0 * math.sin(math.pi * min(1.0, u * 1.35)) + 160.0 * math.sin(2.0 * math.pi * 16.0 * t),
        q=2.1,
    )
    spray = biquad_filter(w, "bandpass", 2850.0, q=1.3)
    bubbles = granular_bursts(
        n, count=78, seed=seed + 2,
        freq_range=(480.0, 2100.0), decay_range=(110.0, 280.0),
        amp_range=(0.20, 0.65), max_grain_s=0.022,
        pitch_bend_range=(600.0, 2600.0),  # upward pitch bend = classic water bubble pop
        env_fn=lambda u: env_ar(u, 1.0, 0.08, 1.8),
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 165.0 * math.exp(-7.5 * t) + 58.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        thump = math.sin(ph) * math.exp(-10.0 * t) * 0.68
        env = env_ar(t, dur, 0.035, 1.75)
        out[i] = thump + (jet[i] * 1.55 + spray[i] * 0.42) * env + bubbles[i] * 0.58

    room = early_reflections(out, [(15.0, 0.22), (37.0, 0.14)], feedback=0.20, damp_hz=3800.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.22, fade_in_s=0.004, fade_out_s=0.045)


def synth_water_bullet_impact(seed: int = 872) -> list[float]:
    """Heavy wave crash & splash impact + dispersing water droplets/foam tail."""
    dur = 0.96
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    w = white_noise(n, seed + 1)

    crash = swept_biquad(p, "lowpass", lambda t, u: 3200.0 * math.exp(-2.6 * u) + 320.0, q=0.9)
    splash = biquad_filter(w, "bandpass", 2300.0, q=1.1)
    droplets = granular_bursts(
        n, count=110, seed=seed + 2,
        freq_range=(600.0, 3200.0), decay_range=(120.0, 320.0),
        amp_range=(0.18, 0.62), max_grain_s=0.020,
        pitch_bend_range=(800.0, 3200.0),
        env_fn=lambda u: math.exp(-1.9 * u),
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 135.0 * math.exp(-8.5 * t) + 48.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        wet_thump = math.sin(ph) * math.exp(-8.0 * t) * 0.85
        env = env_ar(t, dur, 0.012, 1.85)
        out[i] = wet_thump + (crash[i] * 1.35 + splash[i] * 0.55) * env + droplets[i] * 0.62

    room = early_reflections(out, [(17.0, 0.24), (41.0, 0.16), (79.0, 0.09)], feedback=0.20, damp_hz=3600.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.24, fade_in_s=0.004, fade_out_s=0.055)


def synth_clone_poof(seed: int = 881) -> list[float]:
    """Classic anime Shadow Clone smoke-cloud 'poof!'."""
    dur = 0.58
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    w = white_noise(n, seed + 1)

    puff = swept_biquad(p, "lowpass", lambda t, u: 2800.0 * math.exp(-4.8 * u) + 260.0, q=0.95)
    hiss = biquad_filter(w, "bandpass", 1600.0, q=1.0)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 155.0 * math.exp(-12.0 * t) + 52.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        pop = math.sin(ph) * math.exp(-14.0 * t) * 0.72
        env = (min(1.0, t / 0.016) ** 0.75) * math.exp(-5.4 * t)
        out[i] = pop + (puff[i] * 1.45 + hiss[i] * 0.45) * env

    room = early_reflections(out, [(13.0, 0.20), (29.0, 0.12)], feedback=0.16, damp_hz=3200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.20, fade_in_s=0.003, fade_out_s=0.04)


def synth_summon_contract(seed: int = 891) -> list[float]:
    """Kuchiyose: palm slam on stone + huge smoke 'poof!' + deep taiko drum resonance."""
    dur = 1.25
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    w = white_noise(n, seed + 1)

    slam_exc = [w[i] * math.exp(-(i / SAMPLE_RATE) * 180.0) for i in range(n)]
    stone_tap = modal_resonator(slam_exc, [(340.0, 32.0, 0.55), (690.0, 48.0, 0.35), (1240.0, 65.0, 0.22)])
    smoke_poof = swept_biquad(p, "lowpass", lambda t, u: 3100.0 * math.exp(-3.4 * max(0.0, t - 0.04)) + 280.0, q=0.9)

    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        # Taiko drum pitch bend (initial skin tension drop)
        f_taiko = 108.0 * math.exp(-9.0 * t) + 54.0
        ph += 2.0 * math.pi * f_taiko / SAMPLE_RATE
        taiko = (math.sin(ph) * 0.92 + math.sin(ph * 1.58) * 0.26) * math.exp(-3.2 * t)
        poof_env = 0.0 if t < 0.04 else (min(1.0, (t - 0.04) / 0.02) * math.exp(-3.6 * (t - 0.04)))
        out[i] = stone_tap[i] * 0.9 + taiko + smoke_poof[i] * poof_env * 1.35

    room = early_reflections(out, [(21.0, 0.28), (53.0, 0.19), (99.0, 0.12)], feedback=0.26, damp_hz=2800.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.28, fade_in_s=0.004, fade_out_s=0.08)


def synth_kaiten_spin(seed: int = 901) -> list[float]:
    """Hyuga Eight Trigrams Rotation: whipping air blades + clear chakra dome ring."""
    dur = 1.15
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    blades = swept_biquad(p, "bandpass", lambda t, u: 850.0 + 1350.0 * math.sin(2.0 * math.pi * 8.5 * t), q=2.0)
    exc = [p[i] * env_ar(i / SAMPLE_RATE, 0.25, 0.02, 2.2) for i in range(n)]
    dome = modal_resonator(exc, [(659.25, 3.0, 0.34), (987.77, 3.6, 0.26), (1318.5, 4.4, 0.18)])
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        env = env_ar(t, dur, 0.06, 1.55)
        spin = 0.65 + 0.35 * math.sin(2.0 * math.pi * 9.5 * t)
        out[i] = blades[i] * env * spin * 1.35 + dome[i] * 0.72
    room = early_reflections(out, [(18.0, 0.24), (41.0, 0.15)], feedback=0.22, damp_hz=4000.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.18, fade_in_s=0.006, fade_out_s=0.06)


def synth_mud_wall_rise(seed: int = 911) -> list[float]:
    """Doton: tectonic rock rumble, stone scraping, and cascading gravel."""
    dur = 1.35
    n = int(SAMPLE_RATE * dur)
    b = brown_noise(n, seed)
    p = pink_noise(n, seed + 1)

    rumble = biquad_filter(b, "lowpass", 190.0, q=0.85)
    scrape = swept_biquad(p, "bandpass", lambda t, u: 420.0 + 380.0 * u, q=1.8)
    gravel = granular_bursts(
        n, count=110, seed=seed + 2,
        freq_range=(550.0, 2900.0), decay_range=(180.0, 520.0),
        amp_range=(0.20, 0.68), max_grain_s=0.015,
        env_fn=lambda u: math.sin(math.pi * min(1.0, u * 1.15)),
    )
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        env = env_ar(t, dur, 0.06, 1.45)
        out[i] = env * (rumble[i] * 1.85 + scrape[i] * 0.85) + gravel[i] * 0.55
    room = early_reflections(out, [(22.0, 0.24), (53.0, 0.16)], feedback=0.22, damp_hz=2400.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.28, fade_in_s=0.008, fade_out_s=0.08)


def synth_wood_emerge(seed: int = 921, heavier: bool = False) -> list[float]:
    """Mokuton: creaking wood fibers, rapid trunk crackle, and earth burst."""
    dur = 1.35 if heavier else 1.10
    n = int(SAMPLE_RATE * dur)
    b = brown_noise(n, seed)
    p = pink_noise(n, seed + 1)

    earth = biquad_filter(b, "lowpass", 220.0 if heavier else 260.0, q=0.85)
    creak_exc = [p[i] * (0.4 + 0.6 * max(0.0, math.sin(2.0 * math.pi * 22.0 * (i / SAMPLE_RATE)))) for i in range(n)]
    wood_body = modal_resonator(
        creak_exc,
        [(185.0, 6.5, 0.48), (342.0, 8.2, 0.36), (590.0, 11.0, 0.24)],
    )
    snaps = granular_bursts(
        n, count=75 if heavier else 50, seed=seed + 2,
        freq_range=(420.0, 2200.0), decay_range=(130.0, 380.0),
        amp_range=(0.25, 0.80), max_grain_s=0.018,
        env_fn=lambda u: env_ar(u, 1.0, 0.1, 1.5),
    )
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        env = env_ar(t, dur, 0.05, 1.55)
        out[i] = env * (earth[i] * (1.55 if heavier else 1.15) + wood_body[i] * 0.92) + snaps[i] * 0.62
    room = early_reflections(out, [(19.0, 0.24), (47.0, 0.16)], feedback=0.22, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.26, fade_in_s=0.006, fade_out_s=0.07)


def synth_susanoo_activate(seed: int = 931, armor_variant: bool = False) -> list[float]:
    """Majestic spectral chakra flame roar + heavy bone/energy armor lock resonance."""
    dur = 1.48 if not armor_variant else 1.18
    n = int(SAMPLE_RATE * dur)
    b = brown_noise(n, seed)
    p = pink_noise(n, seed + 1)

    aura = swept_biquad(b, "lowpass", lambda t, u: 680.0 * math.exp(-1.5 * u) + 180.0, q=1.0)
    wind = biquad_filter(p, "bandpass", 620.0, q=1.4)
    lock_exc = [0.0] * n
    t_lock = int((0.18 if armor_variant else 0.24) * SAMPLE_RATE)
    for i in range(t_lock, min(n, t_lock + int(0.025 * SAMPLE_RATE))):
        lock_exc[i] = p[i] * math.exp(-(i - t_lock) / SAMPLE_RATE * 140.0)
    armor_ring = modal_resonator(
        lock_exc,
        [(220.0, 2.8, 0.48), (445.0, 3.6, 0.36), (740.0, 4.8, 0.26), (1180.0, 6.2, 0.18)],
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = (88.0 - 28.0 * (t / dur)) if not armor_variant else (112.0 - 32.0 * (t / dur))
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        env = env_ar(t, dur, 0.08, 1.35)
        growl = (0.58 * math.sin(ph + 0.65 * math.sin(ph * 1.5)) + 0.22 * math.sin(ph * 3.0)) * env
        out[i] = growl + (aura[i] * 1.25 + wind[i] * 0.45) * env + armor_ring[i] * 1.15

    room = early_reflections(out, [(26.0, 0.30), (61.0, 0.22), (119.0, 0.14)], feedback=0.30, damp_hz=2800.0)
    return master_sound(
        room,
        target_peak_db=LEVEL_ULTIMATE if not armor_variant else LEVEL_STANDARD,
        drive=1.32, fade_in_s=0.008, fade_out_s=0.10,
    )


def synth_byakugo_activate(seed: int = 941) -> list[float]:
    """Warm seal-release chakra surge + gentle crystalline harmonic bloom."""
    dur = 1.20
    n = int(SAMPLE_RATE * dur)
    p = pink_noise(n, seed)
    air = swept_biquad(p, "bandpass", lambda t, u: 520.0 + 1400.0 * math.sin(math.pi * min(1.0, u * 0.9)), q=1.6)
    exc = [p[i] * env_ar(i / SAMPLE_RATE, 0.28, 0.04, 2.0) for i in range(n)]
    bloom = modal_resonator(
        exc,
        [(523.25, 2.4, 0.36), (659.25, 2.8, 0.28), (783.99, 3.2, 0.26), (1046.5, 4.0, 0.20)],
    )
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        ph += 2.0 * math.pi * (110.0 + 35.0 * smoothstep(0.0, 0.35, t / dur)) / SAMPLE_RATE
        env = env_ar(t, dur, 0.07, 1.5)
        out[i] = env * (math.sin(ph) * 0.36 + air[i] * 0.65) + bloom[i] * 0.95
    room = early_reflections(out, [(22.0, 0.28), (51.0, 0.20), (97.0, 0.12)], feedback=0.28, damp_hz=4200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.14, fade_in_s=0.008, fade_out_s=0.09)


def synth_shadow_strangle(seed: int = 951) -> list[float]:
    """Low, tense dark shadow-creep and tightening bind."""
    dur = 1.05
    n = int(SAMPLE_RATE * dur)
    b = brown_noise(n, seed)
    p = pink_noise(n, seed + 1)
    creep = swept_biquad(p, "bandpass", lambda t, u: 280.0 + 420.0 * (u ** 0.8), q=2.8)
    bed = biquad_filter(b, "lowpass", 170.0, q=1.0)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        u = t / dur
        f = 72.0 - 18.0 * u
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        tighten = 0.6 + 0.4 * math.sin(2.0 * math.pi * (4.0 + 6.0 * u) * t)
        env = env_ar(t, dur, 0.09, 1.5)
        out[i] = env * (math.sin(ph) * 0.48 + bed[i] * 0.95 + creep[i] * 0.9 * tighten)
    room = early_reflections(out, [(19.0, 0.24), (47.0, 0.15)], feedback=0.24, damp_hz=2200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.22, fade_in_s=0.008, fade_out_s=0.08)


def synth_bone_effect(seed: int = 961, shrapnel: bool = False) -> list[float]:
    """Realistic hard calcium bone snaps, cracks, and rapid eruption/burst."""
    dur = 0.68 if shrapnel else 1.15
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    snaps = granular_bursts(
        n, count=52 if shrapnel else 88, seed=seed + 1,
        freq_range=(900.0, 3800.0), decay_range=(180.0, 580.0),
        amp_range=(0.30, 0.92), max_grain_s=0.015,
        env_fn=lambda u: math.exp(-(2.4 if shrapnel else 1.3) * u),
    )
    exc = [w[i] * math.exp(-(i / SAMPLE_RATE) * 90.0) for i in range(n)]
    rattle = modal_resonator(exc, [(680.0, 38.0, 0.45), (1290.0, 48.0, 0.32), (2180.0, 62.0, 0.22)])
    whoosh = biquad_filter(w, "bandpass", 1950.0 if shrapnel else 980.0, q=1.3)
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        env = env_ar(t, dur, 0.012, 2.0)
        out[i] = snaps[i] * 0.85 + rattle[i] * 0.72 + whoosh[i] * env * 0.42
    room = early_reflections(out, [(12.0, 0.20), (29.0, 0.12)], feedback=0.16, damp_hz=3800.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.28, fade_in_s=0.003, fade_out_s=0.04)


# ---------------------------------------------------------------------------
# 3. WEAPONS & EQUIPMENT
# ---------------------------------------------------------------------------

def synth_twin_tanto_draw(seed: int = 971, pitch_mult: float = 1.0) -> list[float]:
    """
    Classic anime tanto draw:
      - Dry wooden scabbard scrape
      - Crisp ringing steel unsheathe ('shiiing!') via modal metal resonator + high-band scrape
    """
    dur = 0.56
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    p = pink_noise(n, seed + 1)

    wood_scrape = swept_biquad(
        [p[i] * env_ar(i / SAMPLE_RATE, 0.20, 0.012, 1.8) for i in range(n)],
        "bandpass", lambda t, u: (780.0 + 950.0 * min(1.0, t / 0.18)) * pitch_mult, q=2.2,
    )
    steel_exc = [0.0] * n
    t_ring = int(0.055 * SAMPLE_RATE)
    for i in range(t_ring, min(n, t_ring + int(0.16 * SAMPLE_RATE))):
        dt = (i - t_ring) / SAMPLE_RATE
        steel_exc[i] = w[i] * math.sin(math.pi * min(1.0, dt / 0.16)) * 0.65

    ring = modal_resonator(
        steel_exc,
        [
            (2180.0 * pitch_mult, 6.2, 0.42),
            (3290.0 * pitch_mult, 7.8, 0.36),
            (4680.0 * pitch_mult, 10.5, 0.26),
            (6120.0 * pitch_mult, 14.0, 0.16),
        ],
    )
    ks = karplus_strong(dur, 1840.0 * pitch_mult, damping=0.991, brightness=0.82, seed=seed + 2)
    out = [wood_scrape[i] * 0.72 + ring[i] * 1.15 + ks[i] * env_ar(i / SAMPLE_RATE, dur, 0.06, 2.2) * 0.22 for i in range(n)]
    room = early_reflections(out, [(11.0, 0.18), (25.0, 0.11)], feedback=0.18, damp_hz=5200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.16, fade_in_s=0.003, fade_out_s=0.04)


def synth_twin_tanto_sheathe(seed: int = 975, pitch_mult: float = 1.0) -> list[float]:
    """Short steel slide followed by crisp wood/metal collar lock ('katchak!')."""
    dur = 0.34
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    p = pink_noise(n, seed + 1)

    slide = swept_biquad(
        [w[i] * env_ar(i / SAMPLE_RATE, 0.13, 0.01, 1.5) for i in range(n)],
        "bandpass", lambda t, u: (3600.0 - 1800.0 * min(1.0, t / 0.12)) * pitch_mult, q=2.6,
    )
    click_exc = [0.0] * n
    c_pos = int(0.115 * SAMPLE_RATE)
    for i in range(c_pos, min(n, c_pos + int(0.010 * SAMPLE_RATE))):
        dt = (i - c_pos) / SAMPLE_RATE
        click_exc[i] = (w[i] * 0.8 + p[i] * 0.4) * math.exp(-dt * 420.0)
    lock_body = modal_resonator(
        click_exc,
        [
            (620.0 * pitch_mult, 44.0, 0.72),
            (1380.0 * pitch_mult, 56.0, 0.48),
            (2840.0 * pitch_mult, 78.0, 0.36),
        ],
    )
    out = [slide[i] * 0.55 + lock_body[i] * 1.35 for i in range(n)]
    room = early_reflections(out, [(9.0, 0.16), (21.0, 0.09)], feedback=0.14, damp_hz=4400.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.20, fade_in_s=0.003, fade_out_s=0.025)


def synth_kunai_thud(seed: int = 505, pitch_mult: float = 1.0) -> list[float]:
    """Steel air slice -> solid wood/earth embed thud + brief blade ring."""
    dur = 0.34
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    exc = [w[i] * math.exp(-(i / SAMPLE_RATE) * 95.0) for i in range(n)]
    wood = biquad_filter(exc, "bandpass", 390.0 * pitch_mult, q=1.5)
    ring = modal_resonator(exc, [(2180.0 * pitch_mult, 28.0, 0.30), (3410.0 * pitch_mult, 36.0, 0.18)])
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 148.0 * pitch_mult * math.exp(-26.0 * t) + 52.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        thud = math.sin(ph) * math.exp(-17.0 * t) * 0.92
        out[i] = thud + wood[i] * 1.05 + ring[i] * 0.85
    room = early_reflections(out, [(9.0, 0.15), (21.0, 0.08)], feedback=0.14, damp_hz=3600.0)
    return master_sound(room, target_peak_db=LEVEL_FREQUENT, drive=1.26, fade_in_s=0.003, fade_out_s=0.022)


def synth_needle_hit(seed: int = 606, pitch_mult: float = 1.0) -> list[float]:
    """Ultra-crisp senbon metallic dart zip & pin-sharp impact tick ('thip/tink')."""
    dur = 0.11
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    exc = [w[i] * math.exp(-(i / SAMPLE_RATE) * 260.0) for i in range(n)]
    tink = modal_resonator(
        exc,
        [(3680.0 * pitch_mult, 52.0, 0.62), (5820.0 * pitch_mult, 68.0, 0.42), (1480.0 * pitch_mult, 88.0, 0.34)],
    )
    snap = biquad_filter(exc, "bandpass", 4400.0 * pitch_mult, q=2.4)
    out = [tink[i] * 1.2 + snap[i] * 1.1 for i in range(n)]
    return master_sound(out, target_peak_db=LEVEL_FREQUENT, drive=1.18, fade_in_s=0.002, fade_out_s=0.012)


def synth_sizzle(seed: int = 707) -> list[float]:
    """Burning explosive paper-tag fuse hiss & lively spark crackles."""
    dur = 2.15
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    hiss = biquad_filter(w, "highpass", 3100.0, q=0.7)
    paper = biquad_filter(w, "bandpass", 1750.0, q=1.2)
    sparks = granular_bursts(
        n, count=115, seed=seed + 1,
        freq_range=(2200.0, 6200.0), decay_range=(240.0, 620.0),
        amp_range=(0.25, 0.85), max_grain_s=0.011,
    )
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        u = t / dur
        mod = 0.70 + 0.30 * math.sin(2.0 * math.pi * 10.5 * t + 0.7 * math.sin(2.0 * math.pi * 2.4 * t))
        cresc = 0.62 + 0.45 * u
        out[i] = (hiss[i] * 0.56 + paper[i] * 0.36) * mod * cresc + sparks[i] * 0.62
    return master_sound(out, target_peak_db=LEVEL_LOOP, drive=1.18, fade_in_s=0.018, fade_out_s=0.05)


def synth_flash_bomb_detonate(seed: int = 981) -> list[float]:
    """
    Realistic Hikaridama flash bomb detonation:
      - Sharp, punchy flash burst + sudden pressure airwave
      - Soft, ear-safe low-mid/mid decaying resonance (NO piercing high-pitched ringing!)
    """
    dur = 0.96
    n = int(SAMPLE_RATE * dur)
    w = white_noise(n, seed)
    p = pink_noise(n, seed + 1)

    blast = swept_biquad(p, "lowpass", lambda t, u: 3800.0 * math.exp(-4.2 * u) + 320.0, q=0.9)
    crackle = granular_bursts(
        n, count=36, seed=seed + 2,
        freq_range=(1100.0, 3400.0), decay_range=(180.0, 480.0),
        amp_range=(0.22, 0.70), max_grain_s=0.012,
        env_fn=lambda u: math.exp(-4.5 * u),
    )
    exc = [w[i] * math.exp(-(i / SAMPLE_RATE) * 180.0) for i in range(n)]
    # Warm, gentle non-piercing shimmer (~660-1180 Hz, strictly avoiding harsh 3-6 kHz whine)
    soft_ring = modal_resonator(exc, [(660.0, 3.8, 0.28), (990.0, 4.9, 0.18), (1180.0, 6.2, 0.10)])
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 160.0 * math.exp(-7.5 * t) + 46.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        pop = math.sin(ph) * math.exp(-9.0 * t) * 0.95
        air = blast[i] * math.exp(-4.2 * t) * 1.45
        out[i] = pop + air + crackle[i] * 0.45 + soft_ring[i] * 0.65

    room = early_reflections(out, [(21.0, 0.26), (51.0, 0.18), (97.0, 0.10)], feedback=0.22, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.30, fade_in_s=0.003, fade_out_s=0.08)


def main() -> int:
    jobs = [
        # abilities (2)
        ("abilities/leap.ogg",                synth_leap(101, 0.56, 1180.0, 195.0)),
        ("abilities/leap2.ogg",               synth_leap(102, 0.52, 1380.0, 222.0)),
        # weapons (10)
        ("weapons/kunai_thud.ogg",            synth_kunai_thud(505, 1.00)),
        ("weapons/kunai_thud2.ogg",           synth_kunai_thud(506, 0.93)),
        ("weapons/needle_hit.ogg",            synth_needle_hit(606, 1.00)),
        ("weapons/needle_hit2.ogg",           synth_needle_hit(607, 1.09)),
        ("weapons/sizzle.ogg",                synth_sizzle(707)),
        ("weapons/twin_tanto_draw.ogg",       synth_twin_tanto_draw(971, 1.00)),
        ("weapons/twin_tanto_draw2.ogg",      synth_twin_tanto_draw(972, 1.06)),
        ("weapons/twin_tanto_sheathe.ogg",    synth_twin_tanto_sheathe(975, 1.00)),
        ("weapons/twin_tanto_sheathe2.ogg",   synth_twin_tanto_sheathe(976, 0.94)),
        ("weapons/flash_bomb_detonate.ogg",   synth_flash_bomb_detonate(981)),
        # jutsu (27)
        ("jutsu/seal_a.ogg",                  synth_hand_seal(201, 0.095, 760.0,  1120.0)),
        ("jutsu/seal_b.ogg",                  synth_hand_seal(202, 0.105, 940.0,  1340.0)),
        ("jutsu/seal_c.ogg",                  synth_hand_seal(203, 0.115, 1160.0, 1620.0)),
        ("jutsu/jutsu_cast.ogg",              synth_jutsu_cast(404)),
        ("jutsu/chidori.ogg",                 synth_chidori_burst(802)),
        ("jutsu/chidori_loop.ogg",            synth_chidori_loop(801)),
        ("jutsu/rasengan.ogg",                synth_rasengan_burst(812)),
        ("jutsu/rasengan_loop.ogg",           synth_rasengan_loop(811)),
        ("jutsu/clone_poof.ogg",              synth_clone_poof(881)),
        ("jutsu/sharingan_activate.ogg",      synth_sharingan_activate(821)),
        ("jutsu/shinra_tensei.ogg",           synth_shinra_tensei(831)),
        ("jutsu/fireball_cast.ogg",           synth_fireball_cast(841)),
        ("jutsu/amaterasu_ignite.ogg",        synth_amaterasu_ignite(851)),
        ("jutsu/kirin_strike.ogg",            synth_kirin_strike(861)),
        ("jutsu/water_bullet_cast.ogg",       synth_water_bullet_cast(871)),
        ("jutsu/water_bullet_impact.ogg",     synth_water_bullet_impact(872)),
        ("jutsu/summon_contract.ogg",         synth_summon_contract(891)),
        ("jutsu/kaiten_spin.ogg",             synth_kaiten_spin(901)),
        ("jutsu/mud_wall_rise.ogg",           synth_mud_wall_rise(911)),
        ("jutsu/wood_emerge.ogg",             synth_wood_emerge(921, heavier=False)),
        ("jutsu/wood_prison_erupt.ogg",       synth_wood_emerge(922, heavier=True)),
        ("jutsu/susanoo_activate.ogg",        synth_susanoo_activate(931, armor_variant=False)),
        ("jutsu/susanoo_armor.ogg",           synth_susanoo_activate(932, armor_variant=True)),
        ("jutsu/byakugo_activate.ogg",        synth_byakugo_activate(941)),
        ("jutsu/shadow_strangle.ogg",         synth_shadow_strangle(951)),
        ("jutsu/bone_dance_erupt.ogg",        synth_bone_effect(961, shrapnel=False)),
        ("jutsu/bone_shrapnel.ogg",           synth_bone_effect(962, shrapnel=True)),
    ]

    hashes: dict[str, str] = {}
    for rel_path, samples in jobs:
        out_path = SOUNDS_ROOT / rel_path
        encode_ogg(samples, out_path)
        data = out_path.read_bytes()
        digest = hashlib.sha256(data).hexdigest()
        if digest in hashes:
            raise RuntimeError(f"Duplicate SHA-256 between {rel_path} and {hashes[digest]}")
        hashes[digest] = rel_path
        print(f"Generated {rel_path:35s} ({len(samples)/SAMPLE_RATE:4.2f}s, {len(data)/1024.0:5.1f} KB)")

    print(f"\nSuccessfully synthesized {len(jobs)} unique core/jutsu/weapon .ogg sounds.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
