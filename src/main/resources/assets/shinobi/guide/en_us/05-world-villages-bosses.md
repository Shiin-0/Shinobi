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
