# Mundo, 5 Grandes Vilas e Chefes

## As 5 Grandes Vilas Shinobi
Geradas com `spacing: 40` e `separation: 20`.

| Vila | Biomas (`has_structure`) | Estrutura Kage |
| --- | --- | --- |
| **Konoha** | `#minecraft:is_forest` | `konoha_plaza` (+ Ichiraku, Portão) |
| **Suna** | `desert`, `badlands`, `eroded_badlands` | `suna_dome` |
| **Kiri** | `river`, `swamp`, `mangrove_swamp`, `beach`, `stony_shore` | `kiri_tower` |
| **Kumo** | `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` | `kumo_peak_tower` |
| **Iwa** | `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills`, `badlands`, `eroded_badlands`, `wooded_badlands` | `iwa_keep` |

## Estruturas Especiais
- **Valley of the End:** `#minecraft:is_jungle` (estátuas de Hashirama e Madara).
- **Chunin Arena:** `plains`, `sunflower_plains`, `forest`.
- **Santuário Myōboku:** `windswept_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `grove`, `dark_forest` (mín. `Y = 70`).
- **Santuário Uchiha:** `#minecraft:is_forest`.
- **Esconderijo Akatsuki:** `#minecraft:is_mountain`.

## Chefes e Elites
| Inimigo | Local | Recompensas principais |
| --- | --- | --- |
| **Campeão Chūnin** | Chunin Arena | Colete Chūnin, 2–4 Metal de Chakra, Ramen, pergaminho aleatório |
| **Chefe Prova Sábio** | Santuário Myōboku | Libera **Modo Sábio**, 25% Manto Sábio, 8% Rasenshuriken, pergaminho vazio, 4–8 Esmeraldas |
| **Guardião Uchiha** | Santuário Uchiha | 25% peça Reinos Combatentes ou Gunbai Uchiwa, pergaminho (Vazio/Chidori/Kirin), Metal de Chakra |
| **Ninja Akatsuki** | Esconderijo Akatsuki | 2–4 Metal de Chakra, Ramen, Fuma Shuriken, pergaminho aleatório, chance de armadura |

## Vilas Vivas (v1.3)

### Reputação da Vila
Cada uma das 5 Grandes Vilas Shinobi mantém sua reputação (`-100` a `+1000`): **Hostil (`< 0`)**, **Forasteiro (`0–99`)**, **Aliado (`100–299`)**, **Honrado (`300–599`, `-10%`)** e **Herói (`600–1000`, `-20%`)**.

### Aldeões, Guardas e Sensei
- Aldeões surgem como **Fornecedor**, **Artesão** ou **Civil**. Guardas **Chunin** e **Jonin** lutam com o elemento da vila (`Konoha` Fogo, `Suna` Vento, `Kiri` Água, `Kumo` Raio, `Iwa` Terra).
- Cada vila tem um **Sensei** perto do Quadro de Missões. **SenseiScreen** oferece suprimentos e até **2 treinos por dia** (`+25%` de sinergia elemental).

### Defesa da Vila (`DEFEND_VILLAGE`)
Com `Genin+` e reputação `Aliado+`, inicie uma defesa de **3 ondas** (recarga de 15 min, requer contribuição ativa, `+65`/`+90` de reputação).
