# Mundo, 5 Grandes Aldeas y Jefes

## Las 5 Grandes Aldeas Shinobi
Generadas con `spacing: 40` y `separation: 20`.

| Aldea | Biomas (`has_structure`) | Estructura Kage |
| --- | --- | --- |
| **Konoha** | `#minecraft:is_forest` | `konoha_plaza` (+ Ichiraku, Puerta) |
| **Suna** | `desert`, `badlands`, `eroded_badlands` | `suna_dome` |
| **Kiri** | `river`, `swamp`, `mangrove_swamp`, `beach`, `stony_shore` | `kiri_tower` |
| **Kumo** | `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` | `kumo_peak_tower` |
| **Iwa** | `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills`, `badlands`, `eroded_badlands`, `wooded_badlands` | `iwa_keep` |

## Estructuras Especiales
- **Valley of the End:** `#minecraft:is_jungle` (estatuas de Hashirama y Madara).
- **Chunin Arena:** `plains`, `sunflower_plains`, `forest`.
- **Santuario Myōboku:** `windswept_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `grove`, `dark_forest` (mín. `Y = 70`).
- **Santuario Uchiha:** `#minecraft:is_forest`.
- **Guarida Akatsuki:** `#minecraft:is_mountain`.

## Jefes y Élite
| Enemigo | Ubicación | Botín principal |
| --- | --- | --- |
| **Campeón Chūnin** | Chunin Arena | Chaleco Chūnin, 2–4 Metal de Chakra, Ramen, pergamino aleatorio |
| **Jefe Prueba Sabio** | Santuario Myōboku | Desbloquea **Modo Sabio**, 25% Capa Sabio, 8% Rasenshuriken, pergamino vacío, 4–8 Esmeraldas |
| **Guardián Uchiha** | Santuario Uchiha | 25% pieza Estados Combatientes o Gunbai Uchiwa, pergamino (Vacío/Chidori/Kirin), Metal de Chakra |
| **Ninja Akatsuki** | Guarida Akatsuki | 2–4 Metal de Chakra, Ramen, Fuma Shuriken, pergamino aleatorio, probabilidad de armadura |

## Aldeas Vivas (v1.3)

### Reputación de Aldea
Cada una de las 5 Grandes Aldeas Shinobi gestiona su reputación (`-100` a `+1000`): **Hostil (`< 0`)**, **Forastero (`0–99`)**, **Aliado (`100–299`)**, **Honrado (`300–599`, `-10%`)** y **Héroe (`600–1000`, `-20%`)**.

### Aldeanos, Guardias y Sensei
- Los aldeanos tienen roles de **Proveedor**, **Artesano** y **Civil**. Los guardias **Chunin** y **Jonin** combaten con el elemento de su aldea (`Konoha` Fuego, `Suna` Viento, `Kiri` Agua, `Kumo` Rayo, `Iwa` Tierra).
- Cada aldea cuenta con un **Sensei** junto al Tablón de Misiones. **SenseiScreen** ofrece suministros por reputación y hasta **2 sesiones de entrenamiento al día** (`+25%` de sinergia elemental).

### Defensa de Aldea (`DEFEND_VILLAGE`)
Desde `Genin+` con reputación `Aliado+`, inicia una defensa de **3 oleadas** (recarga de 15 min, requiere participación activa, `+65`/`+90` de reputación).

## v1.5.0 Endgame: Caza Bingo Activa, Valle del Fin y Líder Akatsuki

- **Caza Bingo Activa (`JONIN+`):** Usa `BingoBookItem` para rastrear **6 objetivos Rango S** (`180–320` bloques, `24000t`). La oleada 3 de `DEFEND_VILLAGE` da intel extra (`+6000t`). Une 3× `crimson_seal_fragment` para **`crimson_summoning_seal`**.
- **Valle del Fin (`valley_of_the_end`):** Rareza tipo Stronghold (`concentric_rings`: `32 / 3 / 128`). Consigue **`valley_seal_map`** (`200` chunks) en Senseis `HONORED+`. Invoca en `valley_altar` (arena protegida `±48m`, `6000t` CD).
- **Líder Akatsuki (3 Fases):** `1000..1750` HP, límite `135.0`/golpe, escudos `66%/33%` (`40t`), cero daño a bloques. Fase II: combos de `Banshō Ten'in`. Fase III: **`Chibaku Tensei`** interrumpible (`>= 90` de daño aturde `40t`).
- **Recompensas:** `chakra_relic_core`, `50/50` **`chakra_receiver_rod`** o **`akatsuki_leader_cloak`**, y **`+100` reputación en las 5 aldeas** (`>= 50.0` daño). Logros: `bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, `interrupt_chibaku`.
