#!/usr/bin/env python3
"""
Generate original layered mono 44.1 kHz OGG Vorbis audio assets for Shinobi v1.4 Phase 1:
  1. src/main/resources/assets/shinobi/sounds/jutsu/eight_trigrams_64_palms.ogg
     - Bagua seal harmonic resonance + 6 accelerating Gentle Fist palm strikes
       synchronized to WAVE_TICKS = [0, 7, 13, 18, 23, 28] (0.00..1.40s).
  2. src/main/resources/assets/shinobi/sounds/jutsu/shadow_sewing.ogg
     - Deep shadow tension stretch + crisp multi-needle piercing / ripping impact.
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
    apply_fades,
    biquad_filter,
    brown_noise,
    dc_block,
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
    dur = 1.95
    n = int(SR * dur)

    # Layer 1: Bagua seal harmonic chakra shimmer bed
    bed = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.04, 1.35)
        f1 = 220.0 + 18.0 * math.sin(2.0 * math.pi * 1.4 * t)
        tone = (
            0.45 * math.sin(2.0 * math.pi * f1 * t)
            + 0.30 * math.sin(2.0 * math.pi * (f1 * 1.5) * t)
            + 0.25 * math.sin(2.0 * math.pi * (f1 * 2.0) * t)
        )
        bed[i] = tone * e

    # Layer 2: 6 accelerating Gentle Fist palm strikes synced to WAVE_TICKS (0, 7, 13, 18, 23, 28)
    wave_times = [0.02, 0.35, 0.65, 0.90, 1.15, 1.40]
    strikes = [0.0] * n
    air_raw = biquad_filter(white_noise(n, 6401), "bandpass", 1900.0, q=1.4)

    for idx, t0 in enumerate(wave_times):
        is_final = idx == len(wave_times) - 1
        start = int(t0 * SR)
        strike_dur = 0.48 if is_final else 0.18
        strike_len = int(strike_dur * SR)
        base_pitch = 165.0 - idx * 8.0 if not is_final else 108.0
        amp = 0.72 + idx * 0.08 if not is_final else 1.25

        for k in range(strike_len):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            env_body = math.exp(-dt * (7.0 if is_final else 20.0))
            env_snap = math.exp(-dt * (28.0 if is_final else 55.0))
            freq = base_pitch * (1.0 + 1.4 * math.exp(-dt * 28.0))
            thump = math.sin(2.0 * math.pi * freq * dt) * env_body
            chakra_ring = math.sin(2.0 * math.pi * (520.0 + idx * 65.0) * dt) * env_snap * 0.42
            palm_snap = air_raw[pos] * env_snap * (0.95 if is_final else 0.70)
            strikes[pos] += (thump * 0.85 + chakra_ring + palm_snap) * amp

    # Layer 3: Subtle wind whoosh under final burst
    whoosh_src = biquad_filter(pink_noise(n, 6402), "bandpass", 680.0, q=0.9)
    whoosh = [0.0] * n
    for i in range(n):
        t = i / SR
        ramp = math.exp(-((t - 1.42) / 0.28) ** 2)
        whoosh[i] = whoosh_src[i] * ramp

    combined = mix(bed, strikes, whoosh, weights=[0.24, 1.0, 0.45])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.008, fade_out_s=0.12)


def synth_shadow_sewing() -> list[float]:
    dur = 1.45
    n = int(SR * dur)

    # Layer 1: Deep stretching shadow rumble
    sub_noise = biquad_filter(brown_noise(n, 7701), "lowpass", 180.0, q=0.8)
    stretch = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.03, 1.6)
        drone = math.sin(2.0 * math.pi * (58.0 + 16.0 * (1.0 - t / dur)) * t)
        stretch[i] = (drone * 0.65 + sub_noise[i] * 0.55) * e

    # Layer 2: Multi-needle piercing/ripping burst (5 staggered spears)
    spear_times = [0.05, 0.11, 0.18, 0.24, 0.32]
    slice_noise = biquad_filter(white_noise(n, 7702), "highpass", 2400.0, q=0.9)
    spears = [0.0] * n
    for idx, t0 in enumerate(spear_times):
        start = int(t0 * SR)
        seg = int(0.32 * SR)
        pitch = 980.0 + idx * 140.0
        for k in range(seg):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            e_rip = math.exp(-dt * 18.0)
            e_metal = math.exp(-dt * 13.0)
            rip = slice_noise[pos] * e_rip * 0.85
            blade = (
                math.sin(2.0 * math.pi * (pitch * (1.0 - 0.35 * min(1.0, dt * 6.0))) * dt) * 0.5
                + math.sin(2.0 * math.pi * (pitch * 1.48) * dt) * 0.22
            ) * e_metal
            spears[pos] += (rip + blade) * (0.72 + 0.07 * idx)

    # Layer 3: Subtle dark tension tail
    tail_noise = biquad_filter(pink_noise(n, 7703), "bandpass", 420.0, q=1.5)
    tail = [tail_noise[i] * env_ar(i / SR, dur, 0.12, 2.2) for i in range(n)]

    combined = mix(stretch, spears, tail, weights=[0.62, 0.92, 0.30])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.008, fade_out_s=0.14)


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
