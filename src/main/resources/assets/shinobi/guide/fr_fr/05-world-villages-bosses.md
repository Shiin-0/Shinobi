# Monde, 5 Grands Villages et Boss

## Les 5 Grands Villages Shinobi
Générés avec `spacing: 40` et `separation: 20`.

| Village | Biomes (`has_structure`) | Bâtiment Kage |
| --- | --- | --- |
| **Konoha** | `#minecraft:is_forest` | `konoha_plaza` (+ Ichiraku, Porte) |
| **Suna** | `desert`, `badlands`, `eroded_badlands` | `suna_dome` |
| **Kiri** | `river`, `swamp`, `mangrove_swamp`, `beach`, `stony_shore` | `kiri_tower` |
| **Kumo** | `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` | `kumo_peak_tower` |
| **Iwa** | `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills`, `badlands`, `eroded_badlands`, `wooded_badlands` | `iwa_keep` |

## Structures Spéciales
- **Valley of the End :** `#minecraft:is_jungle` (statues de Hashirama & Madara).
- **Chunin Arena :** `plains`, `sunflower_plains`, `forest`.
- **Sanctuaire Myōboku :** `windswept_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `grove`, `dark_forest` (min. `Y = 70`).
- **Sanctuaire Uchiha :** `#minecraft:is_forest`.
- **Repaire Akatsuki :** `#minecraft:is_mountain`.

## Boss et Élites
| Ennemi | Lieu | Récompenses clés |
| --- | --- | --- |
| **Champion Chūnin** | Chunin Arena | Veste Chūnin, 2–4 Métal de Chakra, Ramen, parchemin aléatoire |
| **Boss Épreuve Ermite** | Sanctuaire Myōboku | Débloque **Mode Ermite**, 25% Cape Ermite, 8% Rasenshuriken, parchemin vierge, 4–8 Émeraudes |
| **Gardien Uchiha** | Sanctuaire Uchiha | 25% pièce Royaumes Combattants ou Gunbai Uchiwa, parchemin (Vierge/Chidori/Kirin), Métal de Chakra |
| **Ninja Akatsuki** | Repaire Akatsuki | 2–4 Métal de Chakra, Ramen, Fuma Shuriken, parchemin aléatoire, chance d'armure |

## Villages Vivants (v1.3)

### Réputation de Village
Les 5 Grands Villages Shinobi suivent chacun leur réputation (`-100` à `+1000`) : **Hostile (`< 0`)**, **Étranger (`0–99`)**, **Allié (`100–299`)**, **Honoré (`300–599`, `-10%`)** et **Héros (`600–1000`, `-20%`)**.

### Villageois, Gardes et Sensei
- Les villageois sont **Fournisseur**, **Artisan** ou **Civil**. Les gardes **Chunin** et **Jonin** utilisent l'élément de leur village (`Konoha` Feu, `Suna` Vent, `Kiri` Eau, `Kumo` Foudre, `Iwa` Terre).
- Un **Sensei** se trouve près du Tableau des Missions. **SenseiScreen** propose des fournitures et jusqu'à **2 entraînements par jour** (`+25%` de synergie élémentaire).

### Défense du Village (`DEFEND_VILLAGE`)
Dès `Genin+` avec le rang `Allié+`, lancez une défense en **3 vagues** (recharge de 15 min, contribution active requise, `+65`/`+90` de réputation).

## v1.5.0 Endgame : Chasse Bingo Active, Vallée de la Fin et Chef Akatsuki

- **Chasse Bingo Active (`JONIN+`) :** Utilisez `BingoBookItem` pour traquer **6 cibles Rang S** (`180–320` blocs, `24000t`). La vague 3 de `DEFEND_VILLAGE` donne un bonus (`+6000t`). Assemblez 3× `crimson_seal_fragment` en **`crimson_summoning_seal`**.
- **Vallée de la Fin (`valley_of_the_end`) :** Rareté Stronghold (`concentric_rings` : `32 / 3 / 128`). Achetez **`valley_seal_map`** (`200` chunks) auprès des Senseis `HONORED+`. Invoquez sur `valley_altar` (`±48m` protégé, `6000t` CD).
- **Chef Akatsuki (3 Phases) :** `1000..1750` PV, plafond `135.0`/coup, boucliers `66%/33%` (`40t`), zéro destruction. Phase II : combos `Banshō Ten'in`. Phase III : **`Chibaku Tensei`** interruptible (`>= 90` dégâts étourdit `40t`).
- **Récompenses :** `chakra_relic_core`, `50/50` **`chakra_receiver_rod`** ou **`akatsuki_leader_cloak`**, et **`+100` réputation dans les 5 villages** (`>= 50.0` contribution). Succès : `bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, `interrupt_chibaku`.
