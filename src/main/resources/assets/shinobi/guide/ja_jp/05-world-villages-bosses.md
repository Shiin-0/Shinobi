# 世界・五大国とボス

## 五大忍の里
`spacing: 40`、`separation: 20`で生成されます。

| 里 | 生成バイオーム（`has_structure`） | 中心の影の建物 |
| --- | --- | --- |
| **木ノ葉 (Konoha)** | `#minecraft:is_forest` | `konoha_plaza`（一楽・正門含む） |
| **砂 (Suna)** | `desert`, `badlands`, `eroded_badlands` | `suna_dome` |
| **霧 (Kiri)** | `river`, `swamp`, `mangrove_swamp`, `beach`, `stony_shore` | `kiri_tower` |
| **雲 (Kumo)** | `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` | `kumo_peak_tower` |
| **岩 (Iwa)** | `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills`, `badlands`, `eroded_badlands`, `wooded_badlands` | `iwa_keep` |

## 特殊構造物（ランドマーク）
- **終末の谷:** `#minecraft:is_jungle`（柱間・マダラ像）。
- **中忍闘技場:** `plains`, `sunflower_plains`, `forest`。
- **妙木山神社:** `windswept_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `grove`, `dark_forest`（最低`Y = 70`）。
- **うちは神社:** `#minecraft:is_forest`。
- **暁のアジト:** `#minecraft:is_mountain`。

## ボス・精鋭一覧
| 敵 | 場所 | 主な報酬 |
| --- | --- | --- |
| **中忍王者** | 中忍闘技場 | 中忍ベスト、チャクラ金属2–4、一楽ラーメン、ランダム巻物 |
| **仙人試練ボス** | 妙木山神社 | **仙人モード**解放、25%仙人の羽織、8%螺旋手裏剣の巻物、白紙巻物、エメラルド4–8 |
| **うちはの守護者** | うちは神社 | 25%戦国防具または軍配うちわ、巻物（白紙/千鳥/麒麟）、チャクラ金属 |
| **暁の忍** | 暁のアジト | チャクラ金属2–4、ラーメン、風魔手裏剣、ランダム巻物、防具確率 |

## 生きる里 (v1.3)

### 里の評判
五大忍の里はそれぞれ `-100`〜`+1000` の評判を持ちます：**敵対 (`< 0`)**、**よそ者 (`0–99`)**、**同盟 (`100–299`)**、**名誉 (`300–599`, `-10%`)**、**英雄 (`600–1000`, `-20%`)**。

### 村人・警備忍・先生
- 村人は **補給係**・**職人**・**市民** の役割で出現し、**中忍/上忍** 警備忍は各里の性質（木ノ葉=火、砂=風、霧=水、雲=雷、岩=土）で里を守ります。
- 任務掲示板付近の **先生** から **SenseiScreen** を開き、評判に応じた装備補給と1日 **2回までの熟練度修行**（里属性一致で **+25%**）が行えます。

### 里の防衛 (`DEFEND_VILLAGE`)
`下忍以上` かつ評判 `同盟以上` で **3波の防衛戦** を開始できます（クールダウン15分、貢献度条件あり、勝利で評判 `+65`/`+90`）。

## v1.5.0 エンドゲーム：ビンゴ討伐・終末の谷・暁のリーダー

- **アクティブ・ビンゴ討伐（`JONIN+`）：** `BingoBookItem` で **6体のSランク標的** を追跡（`180–320`ブロック、`24000t`制限）。`DEFEND_VILLAGE` 第3波勝利で追加情報（`+6000t`）。`crimson_seal_fragment` 3個で **`crimson_summoning_seal`** を作成。
- **終末の谷（`valley_of_the_end`）：** 要塞同等の希少度（`concentric_rings`: `32 / 3 / 128`）。`HONORED+` の先生から **`valley_seal_map`**（`200`チャンク検索）を入手し、`valley_altar`（`±48m`保護、`6000t` CD）で召喚。
- **暁のリーダー（3段階）：** `1000..1750` HP、単発上限 `135.0`、`66%/33%` シールド（`40t`）、ブロック破壊なし。第2段階は `Banshō Ten'in` 連撃、第3段階 **`Chibaku Tensei`** は `>= 90` ダメージで中断可能（`40t`硬直）。
- **報酬・進捗：** `chakra_relic_core`、**`chakra_receiver_rod`** または **`akatsuki_leader_cloak`**（50/50）、**全5里で `+100` 名声**（`>= 50.0` 貢献）。新進捗：`bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, `interrupt_chibaku`。
