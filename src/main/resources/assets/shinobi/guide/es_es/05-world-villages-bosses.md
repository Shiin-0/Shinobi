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
