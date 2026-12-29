# Jutsu Balance Report

> **Note:** Elements and parity checks are read directly from Java `Ability` definitions (`getChakraElement()`, `getDefault*()`), while numeric costs/cooldowns/damage come from `data/shinobi/jutsus/*.json`. Effective damage includes verified multi-hit, projectile-volley, and DoT tick profiles from Java implementations.

## Configuration Reference

- **Starting Chakra (`STARTING_CHAKRA`):** `100.0` (`ShinobiConfig.java` default)
- **Max Chakra Config (`MAX_CHAKRA_CONFIG`):** `1000.0` (`ShinobiConfig.java` default)
- **Tick Rate:** `20` ticks/second

## Summary Statistics

- **Total Jutsus:** 50
- **Damaging Jutsus (`base_damage > 0`):** 35
- **Utility, Mobility & Mode Jutsus (`base_damage == 0`):** 15
- **Highest Effective DPS:** `phoenix_flower` (6.00 DPS, 30.0 eff. dmg / 5.00s)
- **Highest Effective Total Damage:** `kirin` (64.0 eff. dmg, 145.0 chakra)
- **Highest Chakra Cost:** `shinra_tensei` (160.0 chakra)
- **Jutsus Exceeding Starting Chakra (`>100`):** `amaterasu` (150.0 chakra), `armored_susanoo` (140.0 chakra), `deep_forest_emergence` (120.0 chakra), `eight_trigrams_64_palms` (130.0 chakra), `kirin` (145.0 chakra), `rasenshuriken` (125.0 chakra), `shadow_sewing` (120.0 chakra), `shinra_tensei` (160.0 chakra)
- **Java ↔ JSON Parity Errors:** 0

## Damaging Jutsus (35)

Sorted by Effective DPS (descending).

| Jutsu | Element | Rank | Chakra | Stamina | Cooldown | Base Dmg | Eff. Total Dmg | Eff. DPS | Eff. Dmg/CP | Casts @ 100 CP |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| `phoenix_flower` | `FIRE` | `CHUNIN` | 26.0 | 0.0 | 100t (5.00s) | 7.5 | 30.0 (4 mini fireballs) | 6.00 | 1.15 | 3 |
| `chidori` | `LIGHTNING` | `CHUNIN` | 35.0 | 0.0 | 120t (6.00s) | 26.0 | 26.0 | 4.33 | 0.74 | 2 |
| `hiraishin_level_two` | `NONE` | `ANBU` | 80.0 | 10.0 | 220t (11.00s) | 44.0 | 44.0 | 4.00 | 0.55 | 1 |
| `fireball` | `FIRE` | `GENIN` | 30.0 | 0.0 | 100t (5.00s) | 20.0 | 20.0 | 4.00 | 0.67 | 3 |
| `ash_pile_burning` | `FIRE` | `JONIN` | 45.0 | 0.0 | 180t (9.00s) | 34.0 | 34.0 | 3.78 | 0.76 | 2 |
| `amaterasu` | `FIRE` | `JONIN` | 150.0 | 50.0 | 240t (12.00s) | 30.0 | 45.0 (direct + black fire burn) | 3.75 | 0.30 | 0 (requires >100 max chakra) |
| `vacuum_spheres` | `WIND` | `CHUNIN` | 26.0 | 0.0 | 110t (5.50s) | 6.5 | 19.5 (3 piercing wind spheres) | 3.55 | 0.75 | 3 |
| `chidori_stream` | `LIGHTNING` | `JONIN` | 65.0 | 0.0 | 180t (9.00s) | 30.0 | 30.0 | 3.33 | 0.46 | 1 |
| `stone_spikes` | `EARTH` | `JONIN` | 70.0 | 0.0 | 200t (10.00s) | 32.0 | 32.0 | 3.20 | 0.46 | 1 |
| `water_dragon` | `WATER` | `JONIN` | 75.0 | 0.0 | 220t (11.00s) | 34.0 | 34.0 | 3.09 | 0.45 | 1 |
| `rasenshuriken` | `WIND` | `JONIN` | 125.0 | 0.0 | 420t (21.00s) | 7.5 | 60.0 (~8 vortex DoT ticks) | 2.86 | 0.48 | 0 (requires >100 max chakra) |
| `deep_forest_emergence` | `WATER/EARTH` | `JONIN` | 120.0 | 0.0 | 380t (19.00s) | 27.0 | 54.0 (wave + pillar impact) | 2.84 | 0.45 | 0 (requires >100 max chakra) |
| `digital_shrapnel` | `NONE` | `CHUNIN` | 26.0 | 0.0 | 160t (8.00s) | 4.5 | 22.5 (5 bone bolts volley) | 2.81 | 0.87 | 3 |
| `rasengan` | `NONE` | `CHUNIN` | 40.0 | 0.0 | 160t (8.00s) | 22.0 | 22.0 | 2.75 | 0.55 | 2 |
| `kirin` | `LIGHTNING` | `JONIN` | 145.0 | 0.0 | 500t (25.00s) | 64.0 | 64.0 | 2.56 | 0.44 | 0 (requires >100 max chakra) |
| `earth_dragon_bullet` | `EARTH` | `CHUNIN` | 28.0 | 0.0 | 110t (5.50s) | 14.0 | 14.0 | 2.55 | 0.50 | 3 |
| `shadow_sewing` | `NONE` | `KAGE` | 120.0 | 0.0 | 400t (20.00s) | 50.0 | 50.0 | 2.50 | 0.42 | 0 (requires >100 max chakra) |
| `water_bullet` | `WATER` | `GENIN` | 25.0 | 0.0 | 100t (5.00s) | 12.0 | 12.0 | 2.40 | 0.48 | 4 |
| `eight_trigrams_64_palms` | `NONE` | `KAGE` | 130.0 | 20.0 | 440t (22.00s) | 52.0 | 52.0 | 2.36 | 0.40 | 0 (requires >100 max chakra) |
| `tsukuyomi` | `NONE` | `JONIN` | 95.0 | 0.0 | 360t (18.00s) | 40.0 | 40.0 | 2.22 | 0.42 | 1 |
| `wind_breaker` | `WIND` | `GENIN` | 20.0 | 0.0 | 80t (4.00s) | 8.0 | 8.0 | 2.00 | 0.40 | 5 |
| `shinra_tensei` | `NONE` | `KAGE` | 160.0 | 0.0 | 540t (27.00s) | 52.0 | 52.0 | 1.93 | 0.33 | 0 (requires >100 max chakra) |
| `bone_dance` | `NONE` | `GENIN` | 60.0 | 0.0 | 240t (12.00s) | 7.5 | 22.5 (3 expanding shockwaves) | 1.88 | 0.38 | 1 |
| `hakke_kusho` | `NONE` | `GENIN` | 22.0 | 0.0 | 120t (6.00s) | 11.0 | 11.0 | 1.83 | 0.50 | 4 |
| `armored_susanoo` | `NONE` | `KAGE` | 140.0 | 0.0 | 500t (25.00s) | 42.0 | 42.0 | 1.68 | 0.30 | 0 (requires >100 max chakra) |
| `shadow_strangle` | `NONE` | `CHUNIN` | 32.0 | 0.0 | 240t (12.00s) | 10.0 | 20.0 (bind + strangle ticks) | 1.67 | 0.62 | 3 |
| `wood_prison` | `WATER/EARTH` | `GENIN` | 28.0 | 0.0 | 280t (14.00s) | 3.5 | 21.0 (~6 root crush ticks) | 1.50 | 0.75 | 3 |
| `adamantine_chains` | `NONE` | `CHUNIN` | 70.0 | 0.0 | 220t (11.00s) | 16.0 | 16.0 | 1.45 | 0.23 | 1 |
| `water_encampment_wall` | `WATER` | `CHUNIN` | 28.0 | 0.0 | 160t (8.00s) | 10.0 | 10.0 | 1.25 | 0.36 | 3 |
| `hakke_kaiten` | `NONE` | `CHUNIN` | 30.0 | 0.0 | 200t (10.00s) | 12.0 | 12.0 | 1.20 | 0.40 | 3 |
| `chakra_scalpel` | `NONE` | `CHUNIN` | 26.0 | 0.0 | 180t (9.00s) | 9.0 | 9.0 | 1.00 | 0.35 | 3 |
| `mystical_palm` | `NONE` | `CHUNIN` | 18.0 | 0.0 | 80t (4.00s) | 3.0 | 3.0 | 0.75 | 0.17 | 5 |
| `chakra_transfer` | `NONE` | `CHUNIN` | 35.0 | 0.0 | 200t (10.00s) | 6.0 | 6.0 | 0.60 | 0.17 | 2 |
| `summoning` | `NONE` | `GENIN` | 40.0 | 0.0 | 400t (20.00s) | 6.0 | 6.0 | 0.30 | 0.15 | 2 |
| `shadow_possession` | `NONE` | `GENIN` | 32.0 | 0.0 | 240t (12.00s) | 2.0 | 2.0 | 0.17 | 0.06 | 3 |

## Utility, Mobility & Mode Jutsus (15)

Sorted alphabetically by name.

| Jutsu | Element | Rank | Chakra | Stamina | Cooldown | Base Dmg | Eff. Total Dmg | Eff. DPS | Eff. Dmg/CP | Casts @ 100 CP |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| `byakugan` | `NONE` | `GENIN` | 8.0 | 0.0 | 40t (2.00s) | 0.0 | 0.0 | - | 0.00 | 12 |
| `byakugo_seal` | `NONE` | `ANBU` | 65.0 | 0.0 | 100t (5.00s) | 0.0 | 0.0 | - | 0.00 | 1 |
| `chakra_charge` | `NONE` | `ACADEMY_STUDENT` | 0.0 | 0.0 | 0t (0.00s) | 0.0 | 0.0 | - | - | - |
| `eight_gates` | `NONE` | `JONIN` | 0.0 | 15.0 | 60t (3.00s) | 0.0 | 0.0 | - | - | - |
| `eight_gates_death` | `NONE` | `JONIN` | 0.0 | 35.0 | 200t (10.00s) | 0.0 | 0.0 | - | - | - |
| `hiraishin` | `NONE` | `JONIN` | 30.0 | 5.0 | 50t (2.50s) | 0.0 | 0.0 | - | 0.00 | 3 |
| `kawarimi` | `NONE` | `ACADEMY_STUDENT` | 15.0 | 5.0 | 100t (5.00s) | 0.0 | 0.0 | - | 0.00 | 6 |
| `leap` | `NONE` | `ACADEMY_STUDENT` | 0.0 | 10.0 | 0t (0.00s) | 0.0 | 0.0 | - | - | - |
| `mud_wall` | `EARTH` | `GENIN` | 25.0 | 0.0 | 160t (8.00s) | 0.0 | 0.0 | - | 0.00 | 4 |
| `rinnegan` | `NONE` | `KAGE` | 25.0 | 0.0 | 0t (0.00s) | 0.0 | 0.0 | - | 0.00 | 4 |
| `sage_mode` | `NONE` | `JONIN` | 0.0 | 0.0 | 200t (10.00s) | 0.0 | 0.0 | - | - | - |
| `shadow_clone` | `NONE` | `CHUNIN` | 30.0 | 0.0 | 240t (12.00s) | 0.0 | 0.0 | - | 0.00 | 3 |
| `sharingan` | `NONE` | `GENIN` | 8.0 | 0.0 | 40t (2.00s) | 0.0 | 0.0 | - | 0.00 | 12 |
| `susanoo_ribcage` | `NONE` | `JONIN` | 60.0 | 0.0 | 100t (5.00s) | 0.0 | 0.0 | - | 0.00 | 1 |
| `water_walk` | `NONE` | `ACADEMY_STUDENT` | 2.0 | 0.0 | 0t (0.00s) | 0.0 | 0.0 | - | 0.00 | 50 |

## v1.4 Apex 5-Tier Power Budget & PvP Scaling Summary

| Tier | Category | Target T1 Effective Damage | Jutsus |
| --- | --- | --- | --- |
| **1 — Elite Jonin** | High-impact elemental & control signatures | `28.0 – 36.0` | `water_dragon` (34.0), `ash_pile_burning` (34.0), `stone_spikes` (32.0), `chidori_stream` (30.0) |
| **2 — ANBU / Master** | Precision assassin & high-CC techniques | `38.0 – 48.0` | `amaterasu` (45.0 eff.), `hiraishin_level_two` (44.0), `tsukuyomi` (40.0) |
| **3 — Kage Ultimates** | Standardized `120–160 CP` / `380–540t` CD | `48.0 – 66.0` | `kirin` (64.0), `rasenshuriken` (60.0 eff.), `deep_forest_emergence` (54.0 eff.), `shinra_tensei` (52.0), `eight_trigrams_64_palms` (52.0), `shadow_sewing` (50.0 / 65.0 combo) |
| **4 — Apex Toggle / Defense** | Sustained Kage-tier offense & defense | Matched to Kage band | `armored_susanoo` (42.0 slash), `byakugo_seal`, `eight_gates`, `sage_mode` |
| **5 — Forbidden** | Lethal self-cost apex technique | `82.0 – 95.0` | `eight_gates_death` (Night Guy budget, PvP critical cap `<= 22.0 HP`) |

### PvP Soft-Cap (`JutsuCombatHelper.scalePvpDamage`)
- **PvE (mobs & bosses):** `100%` of raw jutsu damage.
- **PvP Standard:** `raw * 0.55`, soft-capped above `12.0` (`excess * 0.25`) up to **`16.0 HP`** max per hit (prevents one-shot deletions).
- **PvP Forbidden (`eight_gates_death`):** `raw * 0.65`, soft-capped above `16.0` (`excess * 0.35`) up to **`22.0 HP`** max per hit.
- **Mastery Scaling (`T1 → T5`):** Standardized across apex jutsus (`1.00× → 1.12× → 1.25× → 1.40× → 1.60×`), including `shinra_tensei`.

