# 5. Dünya Yapıları, NPC'ler ve Bosslar

Shinobi dünyasında keşfedilmeyi bekleyen **10 büyük yapı**, dost köy ninjaları, düşman kaçak ninjalar ve özel mekaniklere sahip **4 Boss** bulunur.

---

## 10 Dünya Yapısı ve Biyomları

Yapıları kolayca bulmak için **Şinobi İzci Parşömeni** (*Shinobi Tracker Scroll*) kullanabilirsiniz.

### 5 Büyük Şinobi Köyü

| Yapı ID | Köy | Bulunduğu Biyomlar |
| --- | --- | --- |
| `konoha_village` | **Gizli Yaprak Köyü (Konohagakure)** | Orman (Forest) biyomları |
| `suna_village` | **Gizli Kum Köyü (Sunagakure)** | Çöl (Desert) ve Kırgıbayır (Badlands) |
| `kiri_village` | **Gizli Sis Köyü (Kirigakure)** | Nehir (River), Bataklık (Swamp) ve Sahil (Beach) |
| `kumo_village` | **Gizli Bulut Köyü (Kumogakure)** | Yüksek Tepeler (Peaks) ve Rüzgarlı Tepeler |
| `iwa_village` | **Gizli Kaya Köyü (Iwagakure)** | Savan (Savanna), Kırgıbayır ve Taşlı Zirveler |

### 5 Özel Anıt ve Boss Arenası

| Yapı ID | Yapı | Bulunduğu Biyomlar | Önemi |
| --- | --- | --- | --- |
| `uchiha_shrine` | **Uchiha Mabedi** | Orman biyomları | **Uchiha Tapınağı Muhafızı** boss'una ev sahipliği yapar. |
| `akatsuki_hideout` | **Akatsuki Sığınağı** | Dağ biyomları | S-Seviye **Akatsuki** düşmanlarının merkezi. |
| `myobokuzan_shrine` | **Myōbokuzan Tapınağı** | Tepeler, Çayır, Kiraz Korusu, Karanlık Orman | **Kurbağa Bilge Sınav Ustası** buradadır (**Bilge Modu** kilidi!). |
| `chunin_arena` | **Chūnin Sınav Arenası** | Ova (Plains) ve Orman | **Chūnin Sınavı Şampiyonu** boss arenası. |
| `valley_of_the_end` | **Son Vadi (Valley of the End)** | Tropik Orman (Jungle) | İkonik anıt yapısı ve stratejik keşif noktası. |

---

## NPC'ler ve Doğal Düşmanlar

- **Köy Muhafızları & Köylüler:** Her büyük köyde o köye özel **Köy Ninjaları** (koruyucu) ve **Köy Tüccarları** yaşar.
- **Kaçak Ninja (`rogue_ninja`):** Dünyada dolaşan düşman ninjalar; C-Rütbe görevleri ve rütbe terfi öldürmeleri için ana hedeftir.
- **Çakra Kurdu (`chakra_wolf`):** Doğal düşman yaratık.
- **Kage Bunshin (`shadow_clone`) & Kuchiyose (`shinobi_summon`):** Sizin tarafınızda savaşan geçici müttefik varlıklar.

---

## 4 Boss ve Savaş Taktikleri

### 1. Kurbağa Bilge Sınav Ustası (`sage_trial_boss`)
- **Konum:** *Myōbokuzan Tapınağı*
- **Önemi:** Bu boss'u yenmek **Sennin Modo (Bilge Modu)** tekniğinin kilidini açar ve *S-Rütbe: Bilge Sınavı* görevini tamamlar.
- **Hazırlık:** En az **Jōnin** rütbesi, birkaç *Askeri Gıda Hapı*, *Medikal Şinobi Çantası* ve **Kage Bunshin** klonları ile dikkati dağıtmanız önerilir.

### 2. Uchiha Tapınağı Muhafızı (`uchiha_boss`)
- **Konum:** *Uchiha Mabedi*
- **Taktik:** Ateş ve Uchiha tekniklerine karşı *Doton: Doryuheki* (Toprak Duvarı) veya *Suiton* (Su) teknikleriyle karşılık verin. *Kawarimi* (Yer Değiştirme) ile ağır vuruşlardan kaçının.

### 3. Chūnin Sınavı Şampiyonu (`chunin_champion`)
- **Konum:** *Chūnin Sınav Arenası*
- **Önemi:** *A-Seviye: Arena Şampiyonu Düellosu* görevinin hedefidir.
- **Taktik:** Arenadaki dar alanda yüksek hareketlilik için **Choyaku (`X`)** ve **Shuriken/Kunai** ile baskı kurun; el içi teknikler (*Rasengan* / *Chidori*) ile cezalandırın.

### 4. Akatsuki S-Seviye Kaçak Shinobi (`akatsuki_ninja`)
- **Konum:** *Akatsuki Sığınağı* (ve yüksek seviye avlar)
- **Varyantlar:** Modda 3 farklı Akatsuki stili bulunur:
  1. **Kil Fırtınası (Clay Tempest)** — Patlayıcı menzilli baskı
  2. **Alev İllüzyonu (Flame Illusion)** — Ateş ve ilüzyon odaklı
  3. **Gelgit Köpekbalığı (Tide Shark)** — Su ve yakın/orta menzil baskısı
- **Taktik:** A-Rütbe, S-Rütbe ve ANBU görevleri için birden fazla Akatsuki üyesi avlamanız gerekir. **Su + Yıldırım** element kombosu (`1.25×` hasar + yavaşlatma) bu savaşlarda çok etkilidir.

---

**Önceki Bölüm:** [← 4. Eşyalar, Silahlar, Zırhlar ve Tarifler](04-esya-silah-zirh-ve-tarifler.md) | **Sonraki Bölüm:** [6. Komutlar, Ayarlar ve SSS →](06-komutlar-ayarlar-ve-sss.md)


---

## Rütbe Sınavları, Dinamik Pusular ve Köy Etkileşimleri

### Rütbe Sınavı Düellosu
- **Academy → Genin** geçişi sınavsızdır.
- **Genin → Chunin** (`1 Chunin Champion`), **Chunin → Jonin** (`2 Rogue Ninja + 1 Chunin Champion`) ve **Jonin → Kage** (`2 Akatsuki Ninja`) terfi taleplerinde `5 dakikalık` sınav düellosu başlar. Tüm rakipleri yendiğinizde otomatik olarak terfi edersiniz.

### Dinamik Pusu Olayları
- Gece vakti açık arazide (köyler dışında) her `5 dakikada` bir rütbenize göre pusu olasılığı kontrol edilir (oyuncu başına `30 dk` bekleme süresi, `NarutoConfig` üzerinden ayarlanabilir/kapatılabilir):
  - **Genin:** `%5` (`1 Rogue Ninja`)
  - **Chunin:** `%10` (`2–3 Rogue Ninja`)
  - **Jonin:** `%15` (`3–5 Rogue Ninja`) veya `%5` (`1 Akatsuki Ninja`)
  - **Kage:** `%25` (`5–10 Rogue Ninja`) veya `%10` (`1–2 Akatsuki Ninja`)

### Köy Etkileşimleri
- **Görev Panosu Günlük Kumanyası:** Köydeki `MissionBoardBlock` bloğuna **`Shift + Sağ Tık`** yaparak günde 1 kez (`24000 tick`) **1 Ichiraku Ramen + 1 Military Rations Pill** alabilirsiniz.
- **Ichiraku Ramen Buff'ı:** Mevcut can/çakra/stamina yenilemesine ek olarak `3 dakika` (**Speed I + Haste I**) sağlar.
