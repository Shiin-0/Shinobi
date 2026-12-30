# World, 5 Great Villages & Bosses

## The 5 Great Shinobi Villages
Villages generate with `spacing: 40` and `separation: 20`.

| Village | Spawn Biomes (`has_structure`) | Central Kage Structure |
| --- | --- | --- |
| **Konoha** | `#minecraft:is_forest` | `konoha_plaza` (+ Ichiraku, Gate) |
| **Suna** | `desert`, `badlands`, `eroded_badlands` | `suna_dome` |
| **Kiri** | `river`, `swamp`, `mangrove_swamp`, `beach`, `stony_shore` | `kiri_tower` |
| **Kumo** | `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` | `kumo_peak_tower` |
| **Iwa** | `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills`, `badlands`, `eroded_badlands`, `wooded_badlands` | `iwa_keep` |

## Special Structures (Landmarks)
- **Valley of the End:** `#minecraft:is_jungle` (shallow-water enabled, Hashirama & Madara statues).
- **Chunin Arena:** `plains`, `sunflower_plains`, `forest`.
- **Mount Myōboku Shrine:** `windswept_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `grove`, `dark_forest` (minimum `Y = 70`).
- **Uchiha Shrine:** `#minecraft:is_forest`.
- **Akatsuki Hideout:** `#minecraft:is_mountain`.

## Boss & Elite Encounters
| Enemy | Location | Key Drops / Unlocks |
| --- | --- | --- |
| **Chūnin Champion** | Chunin Arena | Chūnin Vest, 2–4 Chakra Metal, Ichiraku Ramen, random jutsu scroll |
| **Sage Trial Boss** | Mount Myōboku Shrine | Unlocks **Sage Mode**, 25% Sage Cloak, 8% Rasenshuriken scroll, Blank Scroll, 4–8 Emeralds |
| **Uchiha Guardian** | Uchiha Shrine | 25% Warring States piece or Gunbai Uchiwa, scroll (Blank/Chidori/Kirin), Chakra Metal |
| **Akatsuki Ninja** | Akatsuki Hideout | 2–4 Chakra Metal, Ichiraku Ramen, Fuma Shuriken, random scroll, armor chance |

## Living Villages (v1.3)

### Village Reputation
Each of the 5 Great Shinobi Villages tracks its own reputation score (`-100` to `+1000`):
- **Hostile (`< 0`)**: Villagers refuse to trade, Sensei interaction is locked, and village guards defend against you. Defeat Rogue or Akatsuki raiders near the village to recover.
- **Outsider (`0–99`)**: Standard villager trades (`0%` discount).
- **Ally (`100–299`)**: Unlocks Sensei mastery training and `DEFEND_VILLAGE` defense events.
- **Honored (`300–599`)**: `-10%` emerald discount with village traders and Sensei.
- **Hero (`600–1000`)**: `-20%` emerald discount and full village prestige access.

### Village NPCs, Roles & Guards
- Villagers spawn as **Supplier** (provisions, basic ninja tools, biome resources), **Artisan** (Japanese building/decor blocks), or **Civilian** (ambient guides).
- Guards spawn as **Chunin** patrols and stronger **Jonin** captains fighting with their village's native element (`Konoha` Fire, `Suna` Wind, `Kiri` Water, `Kumo` Lightning, `Iwa` Earth).
- At night or during a village defense raid, civilians retreat indoors while guards and the Sensei hold the perimeter without damaging village blocks.

### Village Sensei & Training (`SenseiScreen`)
Every Great Shinobi Village features a **Village Sensei** anchored near its Mission Board. Right-click to open the custom **SenseiScreen**:
- **Supply Tab**: Reputation-gated village headbands, Jonin vests, scrolls, and utility gear (discounted at Honored/Hero).
- **Training Tab**: Up to **2 mastery training sessions per Minecraft day** (`Ally+`). Training a jutsu matching the village's element grants a **+25% mastery XP synergy bonus**.

### Village Defense (`DEFEND_VILLAGE`)
Accept the C-Rank **Village Defense** mission (`Genin+`) inside a village (or press **Defend Village** inside `SenseiScreen`) to begin a **3-wave raid** with a boss bar progress tracker:
- Scales with squad size and highest participant rank (Wave 3 spawns a **Rogue Captain** for Genin/Chunin or an **Akatsuki** vanguard for Jonin+).
- Requires active combat contribution (`>= 1` kill or `>= 20` damage) to earn victory reputation (`+65` / `+90`) and mission progress.
- Villages have a **15-minute cooldown** between defenses.

## v1.5.0 Endgame: Active Bingo Hunts, Valley of the End & Akatsuki Leader

- **Active Bingo Hunts (`JONIN+`):** Open `BingoBookItem` to track 1 of **6 S-Rank rogue targets** (`180–320` blocks away, lazy proximity spawn, `24000t` timeout). Wave 3 of `DEFEND_VILLAGE` grants bonus intel (`+6000t` + coordinates). Defeating targets drops `crimson_seal_fragment`; combine 3 to craft **`crimson_summoning_seal`**.
- **Valley of the End (`valley_of_the_end`):** Rare Stronghold-tier monument (`concentric_rings`: `32 / 3 / 128`). Buy **`valley_seal_map`** (`200`-chunk search) from `HONORED+` Senseis. Right-click `valley_altar` with `crimson_summoning_seal` inside the `±48m` protected arena (`6000t` cooldown).
- **Akatsuki Leader Boss (3 Phases):** `1000..1750` HP, `135.0` single-hit cap, forced `66%/33%` shields (`40t`), water walking, zero block griefing.
  - Phase I: Chakra rod volley & telegraphed `Shinra` push.
  - Phase II: Guided `Banshō Ten'in` pull combos & 5-rod fan volley.
  - Phase III: Interruptible **`Chibaku Tensei`** (`>= 90` total damage on boss or core stuns `40t`).
- **Rewards & Advancements:** Guaranteed `chakra_relic_core`, `50/50` **`chakra_receiver_rod`** (OBJ S-Rank weapon) or **`akatsuki_leader_cloak`**, and **`+100` reputation across all 5 villages** (`>= 50.0` contribution). New advancements: `bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, `interrupt_chibaku`.
