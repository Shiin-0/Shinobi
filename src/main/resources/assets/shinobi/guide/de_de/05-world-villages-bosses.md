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
