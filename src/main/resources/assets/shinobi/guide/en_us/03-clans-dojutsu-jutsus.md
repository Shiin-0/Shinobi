# Clans, Dōjutsu & Jutsus

## Hand Seals & Casting
- There is no manual hand-seal keybind combo. Selecting a jutsu with `{{key:key.shinobi.jutsu_wheel}}` and casting with `{{key:key.shinobi.use_jutsu}}` plays an automatic **3-seal sequence** with sound and spark effects.

## Active Clans (7)
| Clan | Highlight / Bonus |
| --- | --- |
| Wandering Shinobi | +20% mastery gain |
| Uchiha Clan | Sharingan, Mangekyō (Amaterasu, Tsukuyomi, Susanoo), Rinnegan |
| Hyūga Clan | Byakugan, Hakke Kusho, Hakke Kaiten |
| Uzumaki Clan | Adamantine Chains |
| Nara Clan | Shadow Possession, Shadow Strangle |
| Senju Clan | Wood Prison, Deep Forest Emergence |
| Kaguya Clan | Bone Dance, Digital Shrapnel |

## Active Dōjutsu (`{{key:key.shinobi.dojutsu}}`)
Only one eye technique can be active at a time; press `{{key:key.shinobi.dojutsu}}` to cycle:
- **Sharingan (Uchiha):** 4 mastery stages (`0` / `200` / `450` / `700`). Dodge scales 12% → 20% → 28% → 35% with night vision, speed, strength, and a nearby slowness/weakness aura.
- **Byakugan (Hyūga, Genin+):** 30-block wall-piercing Glowing detection. Gentle Fist melee locks enemy chakra regen for **5 seconds**.
- **Rinnegan (Uchiha, Kage):** Requires Kage rank, Mangekyō (700+ Sharingan mastery), Armored Susanoo (350+ mastery), 3+ Bosses, and 1+ S-Rank mission. Grants elemental chakra discount, Preta Path projectile absorption (35% DR, ×3 chakra gain), and Shinra Tensei.

## All Active Abilities (48)
- **Utility (3):** Chakra Leap, Water/Wall Walk, Chakra Charge.
- **Core (5):** Fireball, Kawarimi, Rasengan, Chidori, **Kage Bunshin**.
- **Elemental (11):** **Suiton: Teppodama**, Wind Breaker, Mud Wall, Earth Dragon Bullet, Vacuum Spheres, Stone Spikes, Water Dragon, Phoenix Flower, Chidori Stream, Ash Pile Burning, Water Encampment Wall.
- **Medical (2):** Mystical Palm, Chakra Scalpel.
- **Dōjutsu (3):** Sharingan, Byakugan, Rinnegan.
- **Advanced / Forbidden (15):** Amaterasu, Susanoo Ribcage, Eight Gates, Eight Gates Death, Kirin, Wood Prison, Bone Dance, Shadow Possession, Rasenshuriken, Tsukuyomi, Hakke Kusho, Adamantine Chains, Summoning, Hiraishin, Sage Mode.
- **Clan / ANBU / Kage (9):** Hakke Kaiten, Shadow Strangle, Deep Forest Emergence, Chakra Transfer, Digital Shrapnel, Hiraishin Level Two, Byakugo Seal, Armored Susanoo, Shinra Tensei.

### Updated Suiton: Teppodama (Water Bullet)
- **Cost:** 25.0 Chakra | **Cooldown:** 5s | **Base Damage:** 12.0
- Fires a growing heavy water projectile with a **3.2-block splash AoE** (65% splash damage + knockback).
- Extinguishes normal fire within 2 blocks (leaves Amaterasu intact), causes **zero block destruction**, and scales speed/range with mastery.
## Visual Jutsu Tree (`JutsuTab`)
- **3 Categories:** `Elemental`, `Clan`, and `Core & Special` organize all 48 abilities with clear prerequisite edges and mastery indicators (`T1`–`T5`).
- **Quick Loadout:** Select any node to inspect costs, cooldowns, and requirements; click slots `#1`–`#8` (or right-click an unlocked node) to assign or remove.
- **Clan Filter:** Toggle between `All Clans` (your clan highlighted first) and `My Clan`.

## Elemental Combos (8) & HUD
- Triggering synergies displays a compact top-center **Elemental Combo HUD** with particles and layered audio cues:
  - **Water + Lightning:** ×1.25 damage + Slowness II
  - **Earth + Lightning:** ×0.85 grounding reduction behind Mud Wall
  - **Wind + Fire:** ×1.35 speed & explosion radius
  - **Fire + Earth:** ×1.35 molten damage
  - **Fire + Water:** Mid-air clash → blinding Steam Cloud
  - **Wind + Water:** 5m knockback Mist Wave + Slowness I
  - **Earth + Water:** Mud Quagmire trap (Slowness II)
  - **Fire + Ash Cloud:** Chain Ash Detonation
- **Anti-Farm Rewards:** 4s (80t) cooldown per combo type. Enemy hits grant **+5.0 Chakra XP** and **+2 mastery**; environmental triggers grant **+1.5 Chakra XP** only.

## Summoning Contract Synergies (4)
- **Toad (`toad`):** Slam coats enemies in oil (**+25% fire damage**, max **+8.0**, consumed once + 3s ignition).
- **Snake (`snake`):** Venom opens enemies (**×1.18** owner melee/weapon damage for 5s).
- **Slug (`slug`):** Heal Pulse restores **+8 CP** to owner (**+5 CP** squad allies) and grants **×1.25** passive chakra regen for 4s.
- **Ninken (`ninken`):** Strikes mark prey (**Glowing** + **×1.15** damage from owner for 6s).

## v1.5.0 Rinnegan Deva Path Ladder (**56/56** Mastery Scaling)

All **56 jutsus** now scale monotonically across **T1–T5 mastery**. After unlocking **Rinnegan** (`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`), progress through the Deva Path ladder (shared `100t` / 5s lockout):
- **`shinra`:** Non-destructive push (`7.5→11.5m`) & projectile deflection (`1.25×→1.65×`).
- **`bansho_tenin`:** Guided 10t pull (`22→34m`, `2→4` secondary targets).
- **`shinra_tensei`:** Requires `shinra` + `bansho_tenin` (`T3+`).
- **`chibaku_tensei`:** Requires `shinra_tensei` (`T4+`) + `interrupt_chibaku`; `78.0` base damage, hybrid real-block meteor (`6→15m` diameter), `chibakuBreakBlocks` server config (`default: false`).
