# Welt, 5 Große Dörfer und Bosse

## Die 5 Großen Shinobi-Dörfer
Generierung mit `spacing: 40`, `separation: 20`.

| Dorf | Spawn-Biome (`has_structure`) | Kage-Zentrum |
| --- | --- | --- |
| **Konoha** | `#minecraft:is_forest` | `konoha_plaza` (+ Ichiraku, Tor) |
| **Suna** | `desert`, `badlands`, `eroded_badlands` | `suna_dome` |
| **Kiri** | `river`, `swamp`, `mangrove_swamp`, `beach`, `stony_shore` | `kiri_tower` |
| **Kumo** | `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` | `kumo_peak_tower` |
| **Iwa** | `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills`, `badlands`, `eroded_badlands`, `wooded_badlands` | `iwa_keep` |

## Besondere Bauwerke (Landmarks)
- **Valley of the End:** `#minecraft:is_jungle` (Hashirama- & Madara-Statuen).
- **Chunin Arena:** `plains`, `sunflower_plains`, `forest`.
- **Mount-Myōboku-Schrein:** `windswept_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `grove`, `dark_forest` (min. `Y = 70`).
- **Uchiha-Schrein:** `#minecraft:is_forest`.
- **Akatsuki-Versteck:** `#minecraft:is_mountain`.

## Bosse & Elite-Gegner
| Gegner | Ort | Hauptbeute |
| --- | --- | --- |
| **Chūnin-Champion** | Chunin Arena | Chūnin-Weste, 2–4 Chakrametall, Ichiraku Ramen, Zufalls-Schriftrolle |
| **Eremiten-Prüfungsboss** | Mount-Myōboku-Schrein | Schaltet **Eremitenmodus** frei, 25% Umhang, 8% Rasenshuriken-Rolle, Leere Rolle, 4–8 Smaragde |
| **Uchiha-Wächter** | Uchiha-Schrein | 25% Rüstungsteil oder Gunbai Uchiwa, Schriftrolle (Leer/Chidori/Kirin), Chakrametall |
| **Akatsuki-Ninja** | Akatsuki-Versteck | 2–4 Chakrametall, Ramen, Fuma-Shuriken, Zufalls-Schriftrolle, Rüstungschance |

## Lebende Dörfer (v1.3)

### Dorfruf
Jedes der 5 Großen Shinobi-Dörfer verfolgt seinen eigenen Ruf (`-100` bis `+1000`): **Feindlich (`< 0`)**, **Fremder (`0–99`)**, **Verbündeter (`100–299`)**, **Geehrt (`300–599`, `-10%`)** und **Held (`600–1000`, `-20%`)**.

### Dorfbewohner, Wachen & Sensei
- Dorfbewohner erscheinen als **Versorger**, **Handwerker** oder **Zivilist**. **Chunin**- und **Jonin**-Wachen kämpfen mit dem Element ihres Dorfes (`Konoha` Feuer, `Suna` Wind, `Kiri` Wasser, `Kumo` Blitz, `Iwa` Erde).
- Am Auftragstafel-Platz jedes Dorfes steht ein **Dorf-Sensei**. Das **SenseiScreen** bietet Ruf-gestaffelte Ausrüstung und bis zu **2 Meisterschafts-Trainings pro Tag** (`+25%` Element-Synergie).

### Dorfverteidigung (`DEFEND_VILLAGE`)
Mit `Genin+` und Ruf `Verbündeter+` kannst du eine **3-Wellen-Verteidigung** starten (15 Min. Abklingzeit, aktive Kampfbeteiligung erforderlich, `+65`/`+90` Ruf).

## v1.5.0 Endgame: Aktive Bingo-Jagd, Tal des Endes & Akatsuki-Anführer

- **Aktive Bingo-Jagd (`JONIN+`):** Nutze `BingoBookItem` für **6 S-Rang-Ziele** (`180–320` Blöcke, `24000t` Zeitlimit). Welle 3 von `DEFEND_VILLAGE` liefert Bonus-Infos (`+6000t`). 3× `crimson_seal_fragment` ergeben **`crimson_summoning_seal`**.
- **Tal des Endes (`valley_of_the_end`):** Stronghold-Seltenheit (`concentric_rings`: `32 / 3 / 128`). Kaufe **`valley_seal_map`** (`200` Chunks) beim `HONORED+` Sensei. Beschwöre am `valley_altar` (`±48m` Schutz, `6000t` CD).
- **Akatsuki-Anführer (3 Phasen):** `1000..1750` HP, `135.0` Trefferdeckel, `66%/33%` Schilde (`40t`), kein Blockschaden. Phase II nutzt direkte `Banshō Ten'in`-Zugkombos; Phase III **`Chibaku Tensei`** ist bei `>= 90` Schaden unterbrechbar (`40t` Betäubung).
- **Belohnungen:** `chakra_relic_core`, `50/50` **`chakra_receiver_rod`** oder **`akatsuki_leader_cloak`**, **`+100` Ruf in allen 5 Dörfern** (`>= 50.0` Beitrag). Neue Erfolge: `bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, `interrupt_chibaku`.
