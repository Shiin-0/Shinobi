# Dünya, 5 Büyük Köy ve Bosslar

## 5 Büyük Shinobi Köyü
Köyler dünya üretiminde `spacing: 40`, `separation: 20` ayarlarıyla yerleşir.

| Köy | Doğma Biyomları (`has_structure`) | Merkez Kage Binası |
| --- | --- | --- |
| **Konoha** | `#minecraft:is_forest` | `konoha_plaza` (+ Ichiraku, Kapı) |
| **Suna** | `desert`, `badlands`, `eroded_badlands` | `suna_dome` |
| **Kiri** | `river`, `swamp`, `mangrove_swamp`, `beach`, `stony_shore` | `kiri_tower` |
| **Kumo** | `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` | `kumo_peak_tower` |
| **Iwa** | `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills`, `badlands`, `eroded_badlands`, `wooded_badlands` | `iwa_keep` |

## Özel Yapılar (Landmarks)
- **Valley of the End:** `#minecraft:is_jungle` (sığ su destekli, Hashirama & Madara heykelleri).
- **Chunin Arena:** `plains`, `sunflower_plains`, `forest`.
- **Mount Myōboku Tapınağı:** `windswept_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `grove`, `dark_forest` (minimum `Y = 70`).
- **Uchiha Tapınağı:** `#minecraft:is_forest`.
- **Akatsuki Sığınağı:** `#minecraft:is_mountain`.

## Boss ve Elit Karşılaşmalar
| Düşman | Konum | Öne Çıkan Ödüller |
| --- | --- | --- |
| **Chūnin Şampiyonu** | Chunin Arena | Chūnin Yeleği, 2–4 Çakra Metali, Ichiraku Ramen, rastgele jutsu parşömeni |
| **Bilge Sınavı Bossu** | Mount Myōboku Tapınağı | **Bilge Modu** açılır, %25 Bilge Pelerini, %8 Rasenshuriken parşömeni, Boş Parşömen, 4–8 Zümrüt |
| **Uchiha Muhafızı** | Uchiha Tapınağı | %25 Savaşan Devletler parçası veya Gunbai Uchiwa, parşömen (Boş/Chidori/Kirin), Çakra Metali |
| **Akatsuki Ninjası** | Akatsuki Sığınağı | 2–4 Çakra Metali, Ichiraku Ramen, Fuma Shuriken, rastgele parşömen, zırh şansı |

## Yaşayan Köyler (v1.3)

### Köy İtibarı
5 Büyük Shinobi Köyünün her biri kendi itibar puanını (`-100`..`+1000`) ayrı ayrı izler:
- **Düşman (`< 0`)**: Köylüler ticaret yapmaz, Sensei etkileşimi kilitlenir ve muhafızlar savunmaya geçer. Köy yakınında Rogue/Akatsuki yenerek itibarınızı kurtarabilirsiniz.
- **Yabancı (`0–99`)**: Standart köylü takasları (`%0` indirim).
- **Müttefik (`100–299`)**: Sensei ustalık antrenmanı ve `DEFEND_VILLAGE` köy savunması açılır.
- **Onurlu (`300–599`)**: Köylü ve Sensei takaslarında `%10` zümrüt indirimi.
- **Kahraman (`600–1000`)**: `%20` zümrüt indirimi ve tam köy prestiji.

### Köy NPC Rollere & Muhafızlar
- Köylüler **Tedarikçi** (erzak, temel araçlar, biyom kaynakları), **Usta** (Japon yapı/dekor blokları) veya **Sivil** rollerinde doğar.
- Muhafızlar **Chunin** ve daha güçlü **Jonin** rütbelerinde kendi köy elementleriyle savaşır (`Konoha` Ateş, `Suna` Rüzgar, `Kiri` Su, `Kumo` Yıldırım, `Iwa` Toprak).
- Gece veya baskın sırasında siviller iç mekâna çekilir; muhafızlar ve Sensei köy bloklarına zarar vermeden savunma yapar.

### Köy Sensei'si & Antrenman (`SenseiScreen`)
Her köyün Görev Panosu yakınında bir **Köy Sensei'si** bulunur. Sağ tıklayarak özel **SenseiScreen** arayüzünü açın:
- **Tedarik Sekmesi**: İtibar kademeli alınlıklar, Jonin yelekleri, parşömen ve ekipmanlar.
- **Antrenman Sekmesi**: Oyun günü başına en fazla **2 ustalık antrenmanı seansı** (`Müttefik+`). Köy elementiyle eşleşen jutsular **+%25 ustalık XP sinerjisi** kazanır.

### Köy Savunması (`DEFEND_VILLAGE`)
`Genin+` rütbesinde köy içinde C-Rank **Köy Savunması** görevini kabul edin (veya `SenseiScreen`'deki **Köyü Savun** düğmesini kullanın):
- Katılımcı sayısı ve en yüksek rütbeye göre ölçeklenen **3 dalgalı** baskın (Dalga 3: Genin/Chunin için **Kaçak Kaptan**, Jonin+ için **Akatsuki** öncüsü).
- Ödül ve itibar (`+65` / `+90`) için aktif katkı (`>= 1` öldürme veya `>= 20` hasar) gerekir; köy başına **15 dk bekleme süresi** uygulanır.
