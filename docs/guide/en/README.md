# Shinobi – Quick Guide (EN)

The full guide is in Turkish: [docs/guide](../README.md). This is a short English summary.

## Install
1. Install NeoForge `26.3.0.83+` for Minecraft `26.3` with Java 25.
2. Download the JAR from [Releases](https://github.com/Shiin-0/Shinobi/releases) into `.minecraft/mods/`.

## Core systems
- **Chakra & stamina:** jutsus consume chakra; stamina limits physical techniques and double-tap dodging. Both grow with progression.
- **Clans:** Uchiha, Hyūga, Uzumaki, Senju, Nara, Kaguya, Wandering Shinobi – each gives a bloodline and affinities.
- **Jutsus:** 48 data-driven jutsus cast with hand-seal combos and elemental synergies; balance in [JUTSU_BALANCE.md](../../JUTSU_BALANCE.md) and `data/shinobi/jutsus/`.
- **Gear:** kunai, shuriken, legendary swords, headbands, ANBU masks, tactical armor.
- **World:** 5 hidden villages (with `MissionBoardBlock`, rations & ramen), 5 landmarks, rogue shinobi, bosses, and rank-based missions.

## Multiplayer (Squads & PvP Duels)
- **Squads (`/shinobi squad ...` or Ninja Menu → Squad tab):** create up to 4-player persistent squads, invite/kick members via GUI or commands, toggle friendly fire (off by default; covers melee, projectiles, and clones), and share active missions within 64 blocks (per-player cooldowns).
- **Duels (`/shinobi duel ...`):** non-lethal 1v1 sparring duels (ends at 1 HP, no item loss, visible particle arena ring that turns red near the edge) and multiplayer Genin → Chūnin Exam PvP duels (solo NPC exam remains available).

## Mod Compatibility
- **Better Combat:** `weapon_attributes` for all 10 melee-capable shinobi weapons.
- **Curios / Accessories:** data-driven `head`/`hat` tags (headbands & ANBU masks) and `belt` tags (medical pouch, sealed ammo scroll, bingo book, tracker scroll).
- **Jade / WTHIT:** built-in privacy-safe target info HUD automatically hides when Jade or WTHIT is loaded.

## More
Commands, settings and FAQ: [06-komutlar-ayarlar-ve-sss.md](../06-komutlar-ayarlar-ve-sss.md) (TR).
