# Başlangıç, HUD ve İlerleme

## Rehbere Erişim ve HUD
- **Rehberi Aç:** `{{key:key.shinobi.guide}}` tuşuna basın veya Ninja Menüsü (`{{key:key.shinobi.ninja_menu}}`) içindeki **Rehber** düğmesine tıklayın.
- **Chakra ve Stamina Çubukları:** Ekranın sol üstünde mevcut Çakra, Stamina ve aktif teknik durumunuz görünür.
- **Ninja Menüsü (`{{key:key.shinobi.ninja_menu}}`):** Profil, Klan, Jutsu, Görevler ve Takım sekmelerine tek ekrandan erişilir.

## Aktif Tuş Atamaları
| İşlev | Tuş (Canlı) | Açıklama |
| --- | --- | --- |
| Jutsu Çarkı | `{{key:key.shinobi.jutsu_wheel}}` | Basılı tutup seçili yuvayı değiştirin. |
| Jutsu Kullan | `{{key:key.shinobi.use_jutsu}}` | Seçili tekniği kullanır veya kanalize eder. |
| Çakra Topla | `{{key:key.shinobi.chakra_charge}}` | Basılı tutarken Çakra yeniler. |
| Su / Duvar Yürüyüşü | `{{key:key.shinobi.water_walk}}` | Su ve 360° duvar yürüyüşünü açar/kapatır. |
| Çakra Sıçrayışı | `{{key:key.shinobi.leap}}` | Sağlam zeminden ileri sıçrar. |
| Dojutsu | `{{key:key.shinobi.dojutsu}}` | Açık göz tekniklerini değiştirir/açar. |
| Ninja Menüsü | `{{key:key.shinobi.ninja_menu}}` | Ana yönetim ekranını açar. |
| Rehber | `{{key:key.shinobi.guide}}` | Bu rehberi açar. |

Ek hareket kontrolleri: `A`/`D`/`S` tuşuna **çift basış** kaçınma (dodge) yapar; duvara tutunurken `Space` tuşu **Duvar Sıçrayışı** yapar.

## Rütbe Sistemi
| Rütbe | Bonuslar | Bir Sonraki Rütbe Koşulu |
| --- | --- | --- |
| Akademi Öğrencisi | Başlangıç | 120 Çakra, 8 jutsu kullanımı |
| Genin | +25 Çakra, +20 Stamina, +%3 hız, %12 düşme azaltma | 160 Çakra, 130 Stamina, 10 Kaçak Ninja, 3 jutsu (50+ ustalık) |
| Chūnin | +60 Çakra, +45 Stamina, +%6 hız, %24 düşme azaltma | 260 Çakra, 180 Stamina, 1 Akatsuki, 1 ileri jutsu (50+ ustalık) |
| Jōnin | +110 Çakra, +80 Stamina, +%9 hız, %35 düşme azaltma | 380 Çakra, 260 Stamina, 80 düşman, 2+ Akatsuki/Boss, 3+ görev, 4+ yetenek |
| ANBU | +160 Çakra, +110 Stamina, +%12 hız, %45 düşme azaltma | 500 Çakra, 350 Stamina, 100 düşman, 1+ Boss, 1+ S-Rütbe görev, 5+ yetenek |
| Kage | +250 Çakra, +160 Stamina, +%15 hız, %55 düşme azaltma | En üst rütbe |

Ölüm cezası: temel Çakra/Stamina, XP ve ustalık değerlerinde **%5 kayıp** (Sekizinci Kapı / Shimon ölümünde **%25 kayıp**).

## Görev Panosu
- **Görev Panosu** 3×3 çok bloklu bir yapıdır. Herhangi bir parçasına **sağ tık** yapmak doğrudan Görevler sekmesini açar.
- Tamamlanan görevler ödül XP'sini %50 Çakra / %50 Stamina olarak paylaştırır ve varsa eşya ödülü verir.
- Tekrar bekleme süreleri: **D/C** 2 dk, **B/A** 5 dk, **S/ANBU/Kage** 10 dk.

## Ustalık (Mastery) Sistemi
Her tekniğin ustalık sınırı **10.000**'dir. Pratik etkisi 0–700 arasında 5 kademede ölçeklenir:
- **Kademe 1 (0–49):** 1.00× Çakra/Bekleme, 1.00× Güç
- **Kademe 2 (50–149):** 0.90× Çakra/Bekleme, 1.12× Güç
- **Kademe 3 (150–349):** 0.80× Çakra/Bekleme, 1.25× Güç
- **Kademe 4 (350–699):** 0.70× Çakra/Bekleme, 1.40× Güç
- **Kademe 5 (700+):** 0.60× Çakra/Bekleme, 1.60× Güç

Mermi/etki hızı **2.0×**'ye, menzil **+%30–40** artar. Gezgin Shinobi klanı +%20 ustalık kazanımı sağlar; uygun element doğası kazanımı ayrıca artırır.
