#!/usr/bin/env python3
"""
Generate original layered mono 44.1 kHz OGG Vorbis audio assets for Shinobi v1.4 Phase 2:
  1. src/main/resources/assets/shinobi/sounds/jutsu/wood_golem.ogg
     - Deep ancient timber crack/creak + earth awakening bass + living jade chakra resonance.
  2. src/main/resources/assets/shinobi/sounds/jutsu/four_violet_flames.ogg
     - 4-pillar seal slam + humming violet flame barrier + crystalline chakra ring.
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


def synth_wood_golem() -> list[float]:
    dur = 2.15
    n = int(SR * dur)

    # Layer 1: Earth awakening sub-bass rumble
    rumble_src = biquad_filter(brown_noise(n, 8801), "lowpass", 155.0, q=0.8)
    earth = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.04, 1.5)
        sub = math.sin(2.0 * math.pi * (48.0 + 28.0 * math.exp(-t * 3.5)) * t)
        earth[i] = (sub * 0.72 + rumble_src[i] * 0.65) * e

    # Layer 2: Staggered timber groans / heavy wood plate snaps
    crack_src = biquad_filter(white_noise(n, 8802), "bandpass", 640.0, q=2.2)
    wood = [0.0] * n
    for idx, t0 in enumerate((0.06, 0.24, 0.44, 0.68, 0.92)):
        start = int(t0 * SR)
        seg = int(0.32 * SR)
        base_f = 140.0 + idx * 18.0
        for k in range(seg):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            env_c = math.exp(-dt * 12.0)
            snap = crack_src[pos] * math.exp(-dt * 26.0) * 0.90
            body = math.sin(2.0 * math.pi * (base_f * (1.0 - 0.22 * dt)) * dt) * env_c * 0.62
            wood[pos] += (snap + body) * (0.78 + idx * 0.07)

    # Layer 3: Living jade chakra resonance
    jade = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.16, 1.6)
        tone = (
            0.55 * math.sin(2.0 * math.pi * 261.6 * t)
            + 0.30 * math.sin(2.0 * math.pi * 392.0 * t)
            + 0.15 * math.sin(2.0 * math.pi * 523.2 * t)
        )
        jade[i] = tone * e * (0.85 + 0.15 * math.sin(2.0 * math.pi * 3.5 * t))

    combined = mix(earth, wood, jade, weights=[0.85, 0.95, 0.28])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.01, fade_out_s=0.16)


def synth_four_violet_flames() -> list[float]:
    dur = 2.35
    n = int(SR * dur)

    # Layer 1: 4 staggered corner pillar slams
    slam_noise = biquad_filter(brown_noise(n, 9901), "lowpass", 320.0, q=0.9)
    pillars = [0.0] * n
    for idx, t0 in enumerate((0.03, 0.12, 0.21, 0.30)):
        start = int(t0 * SR)
        seg = int(0.45 * SR)
        pitch = 92.0 - idx * 6.0
        for k in range(seg):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            env_b = math.exp(-dt * 8.5)
            thump = math.sin(2.0 * math.pi * (pitch * (1.0 + 1.2 * math.exp(-dt * 20.0))) * dt) * env_b
            dust = slam_noise[pos] * math.exp(-dt * 14.0) * 0.65
            pillars[pos] += (thump * 0.85 + dust) * (0.80 + idx * 0.08)

    # Layer 2: Humming violet flame barrier bed
    flame_src = biquad_filter(pink_noise(n, 9902), "bandpass", 920.0, q=1.15)
    barrier = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.22, 1.35)
        wobble = 0.72 + 0.28 * math.sin(2.0 * math.pi * 5.2 * t)
        barrier[i] = flame_src[i] * e * wobble

    # Layer 3: Crystalline Uzumaki seal chime
    chime = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.08, 1.75)
        tone = (
            0.48 * math.sin(2.0 * math.pi * 587.3 * t)
            + 0.32 * math.sin(2.0 * math.pi * 880.0 * t)
            + 0.20 * math.sin(2.0 * math.pi * 1174.6 * t)
        )
        chime[i] = tone * e

    combined = mix(pillars, barrier, chime, weights=[0.95, 0.62, 0.34])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.01, fade_out_s=0.18)


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    p1 = OUT_DIR / "wood_golem.ogg"
    p2 = OUT_DIR / "four_violet_flames.ogg"
    encode_ogg(synth_wood_golem(), p1)
    encode_ogg(synth_four_violet_flames(), p2)
    print(f"Generated: {p1.relative_to(REPO_ROOT)} ({p1.stat().st_size} bytes)")
    print(f"Generated: {p2.relative_to(REPO_ROOT)} ({p2.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
