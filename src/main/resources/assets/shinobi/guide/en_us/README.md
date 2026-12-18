# Shinobi – Quick Guide (EN)

The full guide is in Turkish: [docs/guide](../README.md). This is a short English summary.

## Install
1. Install NeoForge `26.3.0.83+` for Minecraft `26.3` with Java 25.
2. Download the JAR from [Releases](https://github.com/Shiin-0/Shinobi/releases) into `.minecraft/mods/`.

## Core systems
- **Chakra & stamina:** jutsus consume chakra; stamina limits physical techniques. Both grow with progression.
- **Clans:** Uchiha, Hyūga, Uzumaki, Senju, Nara, Kaguya, Wandering Shinobi – each gives a bloodline and affinities.
- **Jutsus:** 47 data-driven jutsus cast with hand-seal combos; balance in [JUTSU_BALANCE.md](../../JUTSU_BALANCE.md) and `data/shinobi/jutsus/`.
- **Gear:** kunai, shuriken, legendary swords, headbands, tactical armor.
- **World:** 5 hidden villages, 5 landmarks, rogue shinobi, bosses and rank-based missions.

## More
Commands, settings and FAQ: [06-komutlar-ayarlar-ve-sss.md](../06-komutlar-ayarlar-ve-sss.md) (TR).


---

## Combat, Movement & World Progression Updates

### Stamina Double-Tap Dodge / Sidestep
- **Controls:** Double-tap **A** (Left), **D** (Right), or **S** (Back) within `160 ms` (configurable `80–300 ms`; **W** is excluded so normal sprinting is unaffected).
- **Cost & Effects:** Consumes `20` Stamina on ground or water surface, grants `2 ticks` (`0.1s`) of brief i-frames, has a `30-tick` (`1.5s`) cooldown, and triggers a subtle FOV pulse and wind-dust burst. All values are tunable in `NarutoConfig`.

### Ki Nobori (Wall Walk) — Ledge Vault & Wall Jump
- **Ledge Vault:** Reaching the top of a wall while climbing automatically vaults you smoothly onto the ledge.
- **Wall Jump:** Press **Space** while clinging to a wall to kick off in the opposite direction (`6` Stamina, `10-tick` cooldown).

### Expanded Elemental Synergies
- **Fire + Water (Steam Clash):** Mid-air Fireball vs Water Bullet collisions detonate into a `4s` blinding steam cloud.
- **Wind + Water (Mist Wave):** Water Bullet boosted by Wind Shockwave pushes and slows nearby enemies.
- **Earth + Water (Mud Trap):** Earth Bullet hitting wet targets or water creates a `3s` Slowness II mud trap.

### Synchronized Clone Combos
- Casting **Fireball**, **Water Bullet**, **Wind Breaker**, **Rasengan**, or **Chidori** coordinates up to `2` active Shadow Clones within `12` blocks to perform a simultaneous `50%` damage support attack (`40-tick` per-clone cooldown).

### Rank Exam Duels, Dynamic Ambushes & Village Interactions
- **Rank Exam Duels:** Promoting beyond Genin (`Genin -> Chunin`, `Chunin -> Jonin`, `Jonin -> Kage`) starts a `5-minute` promotion duel against rank-scaled opponents. (`Academy -> Genin` remains instant.)
- **Dynamic Ambushes:** At night in open terrain (outside villages), `Genin+` shinobi may face rank-scaled Rogue Ninja or Akatsuki ambushes (checked every `5 min`, `30 min` per-player cooldown, configurable).
- **Village Interactions:** **Shift + Right-Click** on a `MissionBoardBlock` once per Minecraft day (`24000 ticks`) to claim a Daily Ration (`1x Ichiraku Ramen` + `1x Military Rations Pill`). Eating **Ichiraku Ramen** now also grants `3 minutes` of **Speed I** and **Haste I**.
