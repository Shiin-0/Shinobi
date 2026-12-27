#!/usr/bin/env python3
"""
Procedural DSP & foley synthesizer for Shinobi's 15 dedicated boss sound effects
(Phase 4A — Realistic Foley, Beast Resonance & Japanese War Atmosphere).

Uses scripts/generators/sound_dsp.py (zero pip dependencies) to generate 44.1 kHz 16-bit
mono PCM and encode to OGG Vorbis (-q 5) under:
  src/main/resources/assets/shinobi/sounds/boss/*.ogg
"""

from __future__ import annotations

import hashlib
import math
import random
import sys
from pathlib import Path

from sound_dsp import (
    LEVEL_STANDARD,
    LEVEL_ULTIMATE,
    SAMPLE_RATE,
    biquad_filter,
    brown_noise,
    early_reflections,
    encode_ogg,
    env_ar,
    granular_bursts,
    master_sound,
    modal_resonator,
    pink_noise,
    smoothstep,
    swept_biquad,
    white_noise,
)

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
OUT_DIR = REPO_ROOT / "src/main/resources/assets/shinobi/sounds/boss"


def _taiko_hit(n: int, start_s: float, base_hz: float, decay: float, amp: float, noise_seed: int) -> list[float]:
    out = [0.0] * n
    start = int(start_s * SAMPLE_RATE)
    if start >= n:
        return out
    w = white_noise(n - start, noise_seed)
    ph = 0.0
    for k in range(n - start):
        tk = k / SAMPLE_RATE
        f = base_hz * (1.0 + 0.85 * math.exp(-tk * 14.0))
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        skin = (math.sin(ph) * 0.88 + math.sin(ph * 1.56) * 0.24) * math.exp(-tk * decay)
        stick = w[k] * math.exp(-tk * 220.0) * 0.35
        out[start + k] = (skin + stick) * amp
    return out


# ---------------------------------------------------------------------------
# 1. Uchiha Guardian Boss (5 sounds)
#    Dark chakra wave, crisp blade/dojutsu focus, armored Susanoo & taiko drum
# ---------------------------------------------------------------------------

def synth_uchiha_boss_ambient() -> list[float]:
    dur = 1.45
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 101)
    p = pink_noise(n, 102)
    wind = swept_biquad(p, "bandpass", lambda t, u: 340.0 + 210.0 * math.sin(math.pi * u), q=2.2)
    sub_bed = biquad_filter(b, "lowpass", 140.0, q=0.9)
    exc = [0.0] * n
    pos = int(0.18 * SAMPLE_RATE)
    for i in range(pos, min(n, pos + int(0.02 * SAMPLE_RATE))):
        exc[i] = p[i] * math.exp(-(i - pos) / SAMPLE_RATE * 140.0)
    blade = modal_resonator(exc, [(622.25, 3.6, 0.26), (932.33, 4.4, 0.18), (1568.0, 6.0, 0.10)])
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.sin(math.pi * (t / dur)) ** 0.78
        ph += 2.0 * math.pi * (56.0 + 3.0 * math.sin(2.0 * math.pi * 0.9 * t)) / SAMPLE_RATE
        out[i] = env * (math.sin(ph) * 0.42 + sub_bed[i] * 0.95 + wind[i] * 0.62) + blade[i] * 0.85
    room = early_reflections(out, [(29.0, 0.30), (67.0, 0.22), (127.0, 0.14)], feedback=0.28, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.18, fade_in_s=0.04, fade_out_s=0.14)


def synth_uchiha_boss_hurt() -> list[float]:
    dur = 0.48
    n = int(dur * SAMPLE_RATE)
    w = white_noise(n, 103)
    p = pink_noise(n, 104)
    exc = [w[i] * math.exp(-(i / SAMPLE_RATE) * 140.0) for i in range(n)]
    armor = modal_resonator(exc, [(420.0, 18.0, 0.55), (785.0, 22.0, 0.42), (1320.0, 28.0, 0.30)])
    taiko = _taiko_hit(n, 0.0, 78.0, 9.5, 0.72, 105)
    air = biquad_filter(p, "bandpass", 1100.0, q=1.5)
    out = [armor[i] * 1.1 + taiko[i] + air[i] * math.exp(-(i / SAMPLE_RATE) * 11.0) * 0.45 for i in range(n)]
    room = early_reflections(out, [(17.0, 0.22), (41.0, 0.13)], feedback=0.18, damp_hz=3200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.28, fade_in_s=0.004, fade_out_s=0.04)


def synth_uchiha_boss_death() -> list[float]:
    dur = 1.60
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 106)
    p = pink_noise(n, 107)
    boom_lo = biquad_filter(b, "lowpass", 160.0, q=0.85)
    taiko = _taiko_hit(n, 0.0, 58.0, 2.2, 0.95, 108)
    shards = granular_bursts(
        n, count=42, seed=109,
        freq_range=(950.0, 3600.0), decay_range=(18.0, 48.0),
        amp_range=(0.14, 0.38), max_grain_s=0.18,
        env_fn=lambda u: math.exp(-1.9 * u),
    )
    out = [taiko[i] + boom_lo[i] * math.exp(-(i / SAMPLE_RATE) * 1.8) * 1.35 + shards[i] * 0.58 + p[i] * math.exp(-(i / SAMPLE_RATE) * 2.8) * 0.28 for i in range(n)]
    room = early_reflections(out, [(31.0, 0.34), (71.0, 0.24), (139.0, 0.16), (223.0, 0.10)], feedback=0.32, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.30, fade_in_s=0.005, fade_out_s=0.14)


def synth_uchiha_boss_challenge() -> list[float]:
    dur = 1.10
    n = int(dur * SAMPLE_RATE)
    w = white_noise(n, 110)
    p = pink_noise(n, 111)
    # Crisp katana/gunbai draw + taiko warning beat
    scrape = swept_biquad(
        [w[i] * env_ar(i / SAMPLE_RATE, 0.22, 0.015, 2.0) for i in range(n)],
        "bandpass", lambda t, u: 1600.0 + 2600.0 * min(1.0, t / 0.18), q=3.0,
    )
    exc = [0.0] * n
    for i in range(int(0.05 * SAMPLE_RATE), min(n, int(0.18 * SAMPLE_RATE))):
        exc[i] = w[i] * 0.45
    blade = modal_resonator(exc, [(1480.0, 4.8, 0.38), (2340.0, 6.0, 0.28), (3510.0, 8.2, 0.16)])
    taiko = _taiko_hit(n, 0.04, 68.0, 3.8, 0.85, 112)
    swell = swept_biquad(p, "lowpass", lambda t, u: 220.0 + 980.0 * smoothstep(0.0, 0.5, u), q=1.0)
    out = [scrape[i] * 0.65 + blade[i] * 1.1 + taiko[i] + swell[i] * env_ar(i / SAMPLE_RATE, dur, 0.16, 1.7) * 0.55 for i in range(n)]
    room = early_reflections(out, [(24.0, 0.28), (59.0, 0.19), (109.0, 0.12)], feedback=0.26, damp_hz=3600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.24, fade_in_s=0.005, fade_out_s=0.09)


def synth_uchiha_boss_susanoo() -> list[float]:
    dur = 1.65
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 113)
    p = pink_noise(n, 114)
    roar = swept_biquad(b, "lowpass", lambda t, u: 780.0 * math.exp(-1.4 * u) + 160.0, q=1.1)
    wind = biquad_filter(p, "bandpass", 540.0, q=1.5)
    taiko = _taiko_hit(n, 0.02, 56.0, 2.4, 0.92, 115)
    exc = [0.0] * n
    t_lock = int(0.18 * SAMPLE_RATE)
    for i in range(t_lock, min(n, t_lock + int(0.03 * SAMPLE_RATE))):
        exc[i] = p[i] * math.exp(-(i - t_lock) / SAMPLE_RATE * 110.0)
    armor = modal_resonator(exc, [(210.0, 2.6, 0.48), (440.0, 3.5, 0.36), (698.0, 4.4, 0.26)])
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        env = env_ar(t, dur, 0.08, 1.35)
        f = 82.0 - 26.0 * (t / dur)
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        growl = (math.sin(ph + 0.7 * math.sin(ph * 1.5)) * 0.55) * env
        out[i] = growl + (roar[i] * 1.35 + wind[i] * 0.48) * env + taiko[i] + armor[i] * 1.1
    room = early_reflections(out, [(31.0, 0.34), (73.0, 0.24), (143.0, 0.16), (229.0, 0.09)], feedback=0.32, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.34, fade_in_s=0.008, fade_out_s=0.14)


# ---------------------------------------------------------------------------
# 2. Toad Sage Trial Boss (4 sounds)
#    Deep giant-amphibian throat resonance, heavy body thud & echoing roar
# ---------------------------------------------------------------------------

def synth_sage_boss_ambient() -> list[float]:
    dur = 1.15
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 201)
    p = pink_noise(n, 202)
    air = biquad_filter(p, "bandpass", 310.0, q=1.8)
    chest = biquad_filter(b, "lowpass", 160.0, q=0.9)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        # Organic two-pulse giant toad vocal-sac resonance (no buzzy robot harmonics)
        syllable = math.exp(-((t - 0.28) / 0.18) ** 2) + 0.85 * math.exp(-((t - 0.74) / 0.22) ** 2)
        pulse = 0.45 + 0.55 * (max(0.0, math.sin(math.pi * 17.5 * t)) ** 1.4)
        f0 = 66.0 + 16.0 * math.exp(-((t - 0.26) / 0.16) ** 2) - 10.0 * (t / dur)
        ph += 2.0 * math.pi * f0 / SAMPLE_RATE
        sac = math.sin(ph) * 0.65 + math.sin(ph * 2.0) * 0.22 + chest[i] * 0.85
        out[i] = syllable * (sac * pulse + air[i] * 0.42)
    room = early_reflections(out, [(24.0, 0.26), (59.0, 0.16)], feedback=0.22, damp_hz=2200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.20, fade_in_s=0.015, fade_out_s=0.09)


def synth_sage_boss_hurt() -> list[float]:
    dur = 0.48
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 203)
    p = pink_noise(n, 204)
    thud = _taiko_hit(n, 0.0, 72.0, 8.0, 0.88, 205)
    body = biquad_filter(b, "lowpass", 320.0, q=0.9)
    air = biquad_filter(p, "bandpass", 420.0, q=1.5)
    out = [thud[i] + (body[i] * 1.15 + air[i] * 0.55) * math.exp(-(i / SAMPLE_RATE) * 8.5) for i in range(n)]
    room = early_reflections(out, [(17.0, 0.22), (39.0, 0.12)], feedback=0.16, damp_hz=2200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.26, fade_in_s=0.004, fade_out_s=0.04)


def synth_sage_boss_death() -> list[float]:
    dur = 1.48
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 206)
    p = pink_noise(n, 207)
    taiko = _taiko_hit(n, 0.0, 54.0, 2.5, 0.85, 208)
    wind = swept_biquad(p, "bandpass", lambda t, u: 900.0 * math.exp(-1.2 * u) + 260.0, q=1.8)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        f = 74.0 * math.exp(-1.5 * t) + 34.0
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        croak = math.exp(-t * 1.7) * (0.55 + 0.45 * max(0.0, math.sin(math.pi * 12.0 * t))) * math.sin(ph) * 0.65
        out[i] = croak + taiko[i] + (b[i] * 0.85 + wind[i] * 0.62) * math.exp(-t * 1.9)
    room = early_reflections(out, [(31.0, 0.32), (73.0, 0.22), (141.0, 0.14)], feedback=0.28, damp_hz=2400.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.24, fade_in_s=0.01, fade_out_s=0.12)


def synth_sage_boss_roar() -> list[float]:
    dur = 1.56
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 209)
    p = pink_noise(n, 210)
    wind = swept_biquad(p, "bandpass", lambda t, u: 420.0 + 620.0 * math.sin(math.pi * min(1.0, u * 1.1)), q=1.5)
    chest = biquad_filter(b, "lowpass", 190.0, q=0.9)
    taiko = _taiko_hit(n, 0.0, 58.0, 2.8, 0.78, 211)
    exc = [p[i] * env_ar(i / SAMPLE_RATE, 0.25, 0.05, 2.0) for i in range(n)]
    senjutsu = modal_resonator(exc, [(587.33, 2.8, 0.22), (880.0, 3.4, 0.16), (1174.66, 4.4, 0.10)])
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        env = env_ar(t, dur, 0.08, 1.3)
        f = 64.0 + 24.0 * math.sin(math.pi * min(1.0, t / 0.55)) - 14.0 * (t / dur)
        ph += 2.0 * math.pi * f / SAMPLE_RATE
        bellow = (math.sin(ph) * 0.62 + math.sin(ph * 2.0) * 0.20 + chest[i] * 1.25 + wind[i] * 0.68) * env
        out[i] = bellow + taiko[i] + senjutsu[i] * 0.8
    room = early_reflections(out, [(29.0, 0.32), (69.0, 0.24), (139.0, 0.15)], feedback=0.30, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.30, fade_in_s=0.008, fade_out_s=0.12)


# ---------------------------------------------------------------------------
# 3. Akatsuki S-Rank Boss (3 sounds)
#    Ominous bronze cloak chime, dark chakra pressure & tense atmosphere
# ---------------------------------------------------------------------------

def synth_akatsuki_boss_ambient() -> list[float]:
    dur = 1.35
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 301)
    p = pink_noise(n, 302)
    mist = biquad_filter(p, "bandpass", 460.0, q=2.5)
    drone = biquad_filter(b, "lowpass", 130.0, q=1.0)
    exc = [0.0] * n
    pos = int(0.14 * SAMPLE_RATE)
    for i in range(pos, min(n, pos + int(0.014 * SAMPLE_RATE))):
        exc[i] = p[i] * math.exp(-(i - pos) / SAMPLE_RATE * 200.0)
    bell = modal_resonator(exc, [(830.0, 2.8, 0.38), (1248.0, 3.6, 0.26), (2095.0, 5.2, 0.14)])
    out = [(drone[i] * 1.15 + mist[i] * 0.45) * math.sin(math.pi * (i / n)) ** 0.72 + bell[i] * 0.95 for i in range(n)]
    room = early_reflections(out, [(33.0, 0.34), (79.0, 0.24), (151.0, 0.15)], feedback=0.30, damp_hz=3000.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.16, fade_in_s=0.03, fade_out_s=0.12)


def synth_akatsuki_boss_hurt() -> list[float]:
    dur = 0.44
    n = int(dur * SAMPLE_RATE)
    w = white_noise(n, 303)
    exc = [w[i] * math.exp(-(i / SAMPLE_RATE) * 160.0) for i in range(n)]
    obs = modal_resonator(exc, [(640.0, 22.0, 0.46), (1420.0, 28.0, 0.34), (2270.0, 38.0, 0.22)])
    taiko = _taiko_hit(n, 0.0, 92.0, 11.0, 0.72, 304)
    hiss = biquad_filter(w, "bandpass", 2800.0, q=1.5)
    out = [obs[i] * 1.1 + taiko[i] + hiss[i] * math.exp(-(i / SAMPLE_RATE) * 12.0) * 0.36 for i in range(n)]
    room = early_reflections(out, [(16.0, 0.22), (37.0, 0.12)], feedback=0.16, damp_hz=3600.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.28, fade_in_s=0.003, fade_out_s=0.04)


def synth_akatsuki_boss_death() -> list[float]:
    dur = 1.38
    n = int(dur * SAMPLE_RATE)
    b = brown_noise(n, 305)
    p = pink_noise(n, 306)
    taiko = _taiko_hit(n, 0.0, 62.0, 2.6, 0.88, 307)
    whoosh = swept_biquad(p, "bandpass", lambda t, u: 920.0 * math.exp(-1.5 * u) + 220.0, q=1.3)
    exc = [p[i] * math.exp(-(i / SAMPLE_RATE) * 90.0) for i in range(n)]
    dissolve = modal_resonator(exc, [(220.0, 2.4, 0.38), (311.13, 2.9, 0.28), (440.0, 3.6, 0.18)])
    out = [taiko[i] + b[i] * math.exp(-(i / SAMPLE_RATE) * 2.0) * 1.1 + whoosh[i] * math.exp(-(i / SAMPLE_RATE) * 2.2) * 0.8 + dissolve[i] * 0.9 for i in range(n)]
    room = early_reflections(out, [(31.0, 0.32), (73.0, 0.22), (147.0, 0.14)], feedback=0.30, damp_hz=2600.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.26, fade_in_s=0.006, fade_out_s=0.12)


# ---------------------------------------------------------------------------
# 4. Chunin Champion Boss (3 sounds)
#    Crisp blade focus, solid martial guard impact & arena taiko defeat
# ---------------------------------------------------------------------------

def synth_chunin_boss_ambient() -> list[float]:
    dur = 1.02
    n = int(dur * SAMPLE_RATE)
    p = pink_noise(n, 401)
    wind = biquad_filter(p, "bandpass", 1050.0, q=2.0)
    exc = [0.0] * n
    pos = int(0.08 * SAMPLE_RATE)
    for i in range(pos, min(n, pos + int(0.012 * SAMPLE_RATE))):
        exc[i] = p[i] * math.exp(-(i - pos) / SAMPLE_RATE * 240.0)
    chime = modal_resonator(exc, [(1318.5, 4.8, 0.42), (1975.5, 6.0, 0.28), (2637.0, 7.8, 0.16)])
    out = [chime[i] + wind[i] * math.sin(math.pi * (i / n)) * 0.45 for i in range(n)]
    room = early_reflections(out, [(19.0, 0.24), (47.0, 0.15)], feedback=0.20, damp_hz=3800.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.14, fade_in_s=0.01, fade_out_s=0.08)


def synth_chunin_boss_hurt() -> list[float]:
    dur = 0.42
    n = int(dur * SAMPLE_RATE)
    p = pink_noise(n, 402)
    taiko = _taiko_hit(n, 0.0, 102.0, 12.0, 0.85, 403)
    guard = biquad_filter(p, "bandpass", 1280.0, q=1.7)
    out = [taiko[i] + guard[i] * env_ar(i / SAMPLE_RATE, 0.26, 0.015, 2.2) * 0.58 for i in range(n)]
    room = early_reflections(out, [(15.0, 0.18), (33.0, 0.10)], feedback=0.14, damp_hz=3200.0)
    return master_sound(room, target_peak_db=LEVEL_STANDARD, drive=1.24, fade_in_s=0.003, fade_out_s=0.04)


def synth_chunin_boss_death() -> list[float]:
    dur = 1.24
    n = int(dur * SAMPLE_RATE)
    p = pink_noise(n, 404)
    taiko = _taiko_hit(n, 0.0, 68.0, 3.2, 0.90, 405)
    exc = [p[i] * math.exp(-(i / SAMPLE_RATE) * 140.0) for i in range(n)]
    gong = modal_resonator(exc, [(246.94, 2.2, 0.45), (370.0, 2.8, 0.34), (617.0, 3.8, 0.22)])
    out = [taiko[i] + gong[i] * 1.1 for i in range(n)]
    room = early_reflections(out, [(27.0, 0.30), (63.0, 0.22), (121.0, 0.14)], feedback=0.26, damp_hz=2800.0)
    return master_sound(room, target_peak_db=LEVEL_ULTIMATE, drive=1.22, fade_in_s=0.005, fade_out_s=0.11)


SOUNDS = {
    "uchiha_boss_ambient.ogg": synth_uchiha_boss_ambient,
    "uchiha_boss_hurt.ogg": synth_uchiha_boss_hurt,
    "uchiha_boss_death.ogg": synth_uchiha_boss_death,
    "uchiha_boss_challenge.ogg": synth_uchiha_boss_challenge,
    "uchiha_boss_susanoo.ogg": synth_uchiha_boss_susanoo,
    "sage_boss_ambient.ogg": synth_sage_boss_ambient,
    "sage_boss_hurt.ogg": synth_sage_boss_hurt,
    "sage_boss_death.ogg": synth_sage_boss_death,
    "sage_boss_roar.ogg": synth_sage_boss_roar,
    "akatsuki_boss_ambient.ogg": synth_akatsuki_boss_ambient,
    "akatsuki_boss_hurt.ogg": synth_akatsuki_boss_hurt,
    "akatsuki_boss_death.ogg": synth_akatsuki_boss_death,
    "chunin_boss_ambient.ogg": synth_chunin_boss_ambient,
    "chunin_boss_hurt.ogg": synth_chunin_boss_hurt,
    "chunin_boss_death.ogg": synth_chunin_boss_death,
}


def main() -> int:
    hashes: dict[str, str] = {}
    for filename, fn in SOUNDS.items():
        samples = fn()
        out_path = OUT_DIR / filename
        encode_ogg(samples, out_path)
        data = out_path.read_bytes()
        digest = hashlib.sha256(data).hexdigest()
        if digest in hashes:
            raise RuntimeError(f"Duplicate SHA-256 between {filename} and {hashes[digest]}")
        hashes[digest] = filename
        print(f"Generated boss/{filename:28s} ({len(samples)/SAMPLE_RATE:4.2f}s, {len(data)/1024.0:5.1f} KB)")

    print(f"\nSuccessfully synthesized {len(SOUNDS)} unique boss .ogg sounds in {OUT_DIR}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
