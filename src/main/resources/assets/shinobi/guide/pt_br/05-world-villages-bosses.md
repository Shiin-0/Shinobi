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

## v1.5.0 Endgame: Caça Bingo Ativa, Vale do Fim e Líder Akatsuki

- **Caça Bingo Ativa (`JONIN+`):** Use `BingoBookItem` para rastrear **6 alvos Rank S** (`180–320` blocos, `24000t`). A onda 3 de `DEFEND_VILLAGE` dá intel bônus (`+6000t`). Combine 3× `crimson_seal_fragment` em **`crimson_summoning_seal`**.
- **Vale do Fim (`valley_of_the_end`):** Raridade de Stronghold (`concentric_rings`: `32 / 3 / 128`). Compre **`valley_seal_map`** (`200` chunks) com Senseis `HONORED+`. Invoque no `valley_altar` (`±48m` protegido, `6000t` CD).
- **Líder Akatsuki (3 Fases):** `1000..1750` HP, teto `135.0`/golpe, escudos `66%/33%` (`40t`), zero destruição. Fase II: combos de `Banshō Ten'in`. Fase III: **`Chibaku Tensei`** interrompível (`>= 90` de dano atordoa `40t`).
- **Recompensas:** `chakra_relic_core`, `50/50` **`chakra_receiver_rod`** ou **`akatsuki_leader_cloak`**, e **`+100` reputação nas 5 vilas** (`>= 50.0` contribuição). Conquistas: `bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, `interrupt_chibaku`.
