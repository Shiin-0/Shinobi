#!/usr/bin/env python3
"""
Generate original layered mono 44.1 kHz OGG Vorbis audio assets for Shinobi v1.4 Phase 1 (Polished):
  1. src/main/resources/assets/shinobi/sounds/jutsu/eight_trigrams_64_palms.ogg
     - ~3.10s Bagua seal resonance + 6 accelerating Gentle Fist palm strikes synced to
       WAVE_TICKS = [8, 18, 27, 35, 42, 54] (0.40, 0.90, 1.35, 1.75, 2.10, 2.70s)
       with a 12-tick tension swell before the heavy sub-bass 64th Palm climax.
  2. src/main/resources/assets/shinobi/sounds/jutsu/shadow_sewing.ogg
     - ~1.75s deep shadow stretch + heavier multi-needle impalement + low sub-bass
       tension pulse for the two-stage execution.
"""

from pathlib import Path
import math
import sys

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from sound_dsp import (
    SAMPLE_RATE as SR,
    LEVEL_ULTIMATE,
    biquad_filter,
    brown_noise,
    early_reflections,
    encode_ogg,
    env_ar,
    master_sound,
    mix,
    pink_noise,
    white_noise,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "sounds" / "jutsu"


def synth_eight_trigrams_64_palms() -> list[float]:
    dur = 3.15
    n = int(SR * dur)

    # Layer 1: Bagua seal harmonic chakra shimmer bed with subtle tension rise before t=2.70s
    bed = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.05, 1.25)
        tension = 1.0 + 0.48 * math.exp(-((t - 2.42) / 0.24) ** 2)
        f1 = 210.0 + 26.0 * (t / dur) + 12.0 * math.sin(2.0 * math.pi * 1.6 * t)
        tone = (
            0.45 * math.sin(2.0 * math.pi * f1 * t)
            + 0.30 * math.sin(2.0 * math.pi * (f1 * 1.5) * t)
            + 0.25 * math.sin(2.0 * math.pi * (f1 * 2.0) * t)
        )
        bed[i] = tone * e * tension

    # Layer 2: Opening ground seal thump + 6 accelerating Gentle Fist strikes (t = 8,18,27,35,42,54)
    wave_times = [0.02, 0.40, 0.90, 1.35, 1.75, 2.10, 2.70]
    strikes = [0.0] * n
    air_raw = biquad_filter(white_noise(n, 6411), "bandpass", 1850.0, q=1.35)

    for idx, t0 in enumerate(wave_times):
        is_open = idx == 0
        is_final = idx == len(wave_times) - 1
        start = int(t0 * SR)
        strike_dur = 0.52 if is_final else (0.30 if is_open else 0.21)
        strike_len = int(strike_dur * SR)
        base_pitch = 88.0 if is_final else (96.0 if is_open else 168.0 - idx * 9.0)
        amp = 1.40 if is_final else (0.95 if is_open else 0.72 + idx * 0.09)

        for k in range(strike_len):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            env_body = math.exp(-dt * (5.6 if is_final else 16.0))
            env_snap = math.exp(-dt * (22.0 if is_final else 48.0))
            freq = base_pitch * (1.0 + 1.5 * math.exp(-dt * 24.0))
            thump = math.sin(2.0 * math.pi * freq * dt) * env_body
            sub_drop = math.sin(2.0 * math.pi * (46.0 + 38.0 * math.exp(-dt * 12.0)) * dt) * env_body if is_final else 0.0
            chakra_ring = math.sin(2.0 * math.pi * (480.0 + idx * 72.0) * dt) * env_snap * 0.40
            palm_snap = air_raw[pos] * env_snap * (1.05 if is_final else 0.72)
            strikes[pos] += (thump * 0.85 + sub_drop * 0.65 + chakra_ring + palm_snap) * amp

    # Layer 3: Rising air whoosh peaking at the 64th Palm climax (t=2.70s)
    whoosh_src = biquad_filter(pink_noise(n, 6412), "bandpass", 620.0, q=0.85)
    whoosh = [0.0] * n
    for i in range(n):
        t = i / SR
        ramp = math.exp(-((t - 2.68) / 0.34) ** 2)
        whoosh[i] = whoosh_src[i] * ramp

    combined = mix(bed, strikes, whoosh, weights=[0.26, 1.0, 0.48])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.008, fade_out_s=0.16)


def synth_shadow_sewing() -> list[float]:
    dur = 1.75
    n = int(SR * dur)

    # Layer 1: Deep stretching shadow rumble + sub-bass growl
    sub_noise = biquad_filter(brown_noise(n, 7711), "lowpass", 165.0, q=0.8)
    stretch = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.03, 1.45)
        drone = (
            0.70 * math.sin(2.0 * math.pi * (50.0 + 18.0 * (1.0 - t / dur)) * t)
            + 0.30 * math.sin(2.0 * math.pi * 100.0 * t)
        )
        stretch[i] = (drone * 0.68 + sub_noise[i] * 0.62) * e

    # Layer 2: Multi-needle piercing/ripping volley (8 staggered shadow spears)
    spear_times = [0.04, 0.09, 0.14, 0.20, 0.26, 0.32, 0.39, 0.47]
    slice_noise = biquad_filter(white_noise(n, 7712), "highpass", 2200.0, q=0.85)
    spears = [0.0] * n
    for idx, t0 in enumerate(spear_times):
        start = int(t0 * SR)
        seg = int(0.36 * SR)
        pitch = 920.0 + idx * 115.0
        for k in range(seg):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            e_rip = math.exp(-dt * 15.0)
            e_metal = math.exp(-dt * 11.5)
            rip = slice_noise[pos] * e_rip * 0.90
            blade = (
                math.sin(2.0 * math.pi * (pitch * (1.0 - 0.36 * min(1.0, dt * 6.0))) * dt) * 0.52
                + math.sin(2.0 * math.pi * (pitch * 1.48) * dt) * 0.24
            ) * e_metal
            spears[pos] += (rip + blade) * (0.68 + 0.06 * idx)

    # Layer 3: Subtle dark tension tail
    tail_noise = biquad_filter(pink_noise(n, 7713), "bandpass", 390.0, q=1.4)
    tail = [tail_noise[i] * env_ar(i / SR, dur, 0.14, 1.9) for i in range(n)]

    combined = mix(stretch, spears, tail, weights=[0.70, 0.95, 0.34])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.008, fade_out_s=0.16)


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    p1 = OUT_DIR / "eight_trigrams_64_palms.ogg"
    p2 = OUT_DIR / "shadow_sewing.ogg"
    encode_ogg(synth_eight_trigrams_64_palms(), p1)
    encode_ogg(synth_shadow_sewing(), p2)
    print(f"Generated: {p1.relative_to(REPO_ROOT)} ({p1.stat().st_size} bytes)")
    print(f"Generated: {p2.relative_to(REPO_ROOT)} ({p2.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
