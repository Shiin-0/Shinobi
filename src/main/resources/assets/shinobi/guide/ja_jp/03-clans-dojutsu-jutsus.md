# 一族・瞳術・術一覧

## 印と発動
- 手動の印コマンドはありません。`{{key:key.shinobi.jutsu_wheel}}`で術を選び`{{key:key.shinobi.use_jutsu}}`で発動すると**3段階の自動印**演出が再生されます。

## 有効な一族（7）
| 一族 | 特徴 / ボーナス |
| --- | --- |
| さすらいの忍 | 熟練度獲得+20% |
| うちは一族 | 写輪眼、万華鏡（天照・月読・須佐能乎）、輪廻眼 |
| 日向一族 | 白眼、八卦空掌、八卦掌回天 |
| うずまき一族 | 金剛封鎖 |
| 奈良一族 | 影真似、影首縛り |
| 千手一族 | 木遁・木錠壁、樹界降誕 |
| かぐや一族 | 屍骨脈・唐松の舞、十指穿弾 |

## 有効な瞳術（`{{key:key.shinobi.dojutsu}}`）
- **写輪眼（うちは）:** 4段階（`0` / `200` / `450` / `700`）。回避率12%→20%→28%→35%、暗視・速度・攻撃強化・周囲弱体化オーラ。
- **白眼（日向、下忍+）:** 30ブロック先の壁越し発光探知。柔拳の近接攻撃で敵のチャクラ回復を**5秒間**封じます。
- **輪廻眼（うちは、影）:** 影階級、万華鏡（700+）、鎧須佐能乎（350+）、ボス3+、S級任務1+が必要。属性消費軽減、餓鬼道吸収（35%軽減、×3チャクラ）、神羅天征を使用可能。

## 全48種の術・能力
- **補助 (3):** チャクラ跳躍、水面/壁歩行、チャクラ練り。
- **基本 (5):** Fireball、Kawarimi、Rasengan、Chidori、**Kage Bunshin**。
- **属性 (11):** **Suiton: Teppodama**、Wind Breaker、Mud Wall、Earth Dragon Bullet、Vacuum Spheres、Stone Spikes、Water Dragon、Phoenix Flower、Chidori Stream、Ash Pile Burning、Water Encampment Wall。
- **医療 (2):** Mystical Palm、Chakra Scalpel。
- **瞳術 (3):** Sharingan、Byakugan、Rinnegan。
- **上級 / 禁術 (15):** Amaterasu、Susanoo Ribcage、Eight Gates、Eight Gates Death、Kirin、Wood Prison、Bone Dance、Shadow Possession、Rasenshuriken、Tsukuyomi、Hakke Kusho、Adamantine Chains、Summoning、Hiraishin、Sage Mode。
- **一族 / 暗部 / 影 (9):** Hakke Kaiten、Shadow Strangle、Deep Forest Emergence、Chakra Transfer、Digital Shrapnel、Hiraishin Level Two、Byakugo Seal、Armored Susanoo、Shinra Tensei。

### 刷新された Suiton: Teppodama（水鉄砲）
- **消費:** チャクラ25.0 | **CT:** 5秒 | **基礎ダメージ:** 12.0
- 飛翔中に成長する大型の水弾を放ち、**3.2ブロック範囲**にスプラッシュ（65%範囲ダメージ+ノックバック）。
- 2ブロック以内の通常炎を消火（天照は残る）、**ブロック破壊なし**。
## ビジュアル術ツリー (`JutsuTab`)
- **3カテゴリ：** `性質`・`一族`・`基本・特殊`で全48術を前提ラインと熟練度（`T1`–`T5`）付きで整理します。
- **クイック装備：** ノード選択で詳細確認、`#1`–`#8`クリック（または解放済みノード右クリック）で即座に装着・解除できます。

## 属性コンボ (8) とHUD
- コンボ発動時、画面上部中央にコンパクトな**属性コンボHUD**が表示されます：
  - **水＋雷：** ×1.25ダメージ＋鈍足II
  - **土＋雷：** 土流壁背後で×0.85軽減
  - **風＋火：** ×1.35速度＆爆発範囲
  - **火＋土：** ×1.35溶融ダメージ
  - **火＋水：** 空中衝突→蒸気雲（盲目）
  - **風＋水：** 5mノックバック＋鈍足I
  - **土＋水：** 泥沼トラップ（鈍足II）
  - **火＋灰雲：** 灰爆発
- **ファーム対策報酬：** コンボ別に4秒（80t）のCD。敵命中で**+5.0チャクラXP**＆**+2熟練度**、環境発動は**+1.5チャクラXP**のみ。

## 口寄せ契約シナジー (4)
- **ガマ (`toad`)：** 強打で油付与（炎ダメージ**+25%**、最大**+8.0**、1回消費＋3秒燃焼）。
- **ヘビ (`snake`)：** 毒で隙を作り5秒間、主の近接攻撃**×1.18**。
- **ナメクジ (`slug`)：** 回復脈動で主に**+8 CP**（味方**+5 CP**）＆4秒間チャクラ回復**×1.25**。
- **忍犬 (`ninken`)：** 攻撃で獲物をマーキング（6秒間**発光**＋主のダメージ**×1.15**）。

## v1.5.0 輪廻眼・天道ルート（**56/56** 熟練度スケール）

全 **56術** が **T1–T5** で強化されます。**輪廻眼**（`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`）解放後、共通 `100t`（5秒）ロックで **`shinra`** (`7.5→11.5m`)・**`bansho_tenin`** (`22→34m`) → **`shinra_tensei`** → **`chibaku_tensei`**（基礎ダメージ `78.0`、`chibakuBreakBlocks = false`）。
