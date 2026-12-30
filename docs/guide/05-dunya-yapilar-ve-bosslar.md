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


## Yaşayan Köyler Sistemleri (`v1.3`)

### Köy İtibarı (`-100..+1000`)
| Kademe | Puan | Etki |
| --- | --- | --- |
| **Hostile (Düşman)** | `-100..-1` | Ticaret ve Sensei kapalı, köy muhafızları savunmaya geçer |
| **Outsider (Yabancı)** | `0..99` | Standart köylü ticareti (`%0` indirim) |
| **Ally (Müttefik)** | `100..299` | Sensei ustalık antrenmanı ve `DEFEND_VILLAGE` açılır |
| **Honored (Onurlu)** | `300..599` | Köylü/Sensei takaslarında `-%10` zümrüt indirimi |
| **Hero (Kahraman)** | `600..1000` | Köylü/Sensei takaslarında `-%20` zümrüt indirimi |

### Köy NPC'leri, Sensei ve `SenseiScreen`
- Köylüler **SUPPLIER**, **ARTISAN** ve **CIVILIAN** rollerinde JSON veri güdümlü (`data/shinobi/villager_trades/`) takas yapar.
- Muhafızlar **CHUNIN** ve **JONIN** rütbelerinde kendi köy elementleriyle savaşır ve köy bloklarına zarar vermez.
- Her köyün `MissionBoardBlock` yanında bir **`VillageSenseiEntity`** bulunur. Özel **`SenseiScreen`** üzerinden itibar kademeli tedarik alabilir ve oyun günü başına en fazla **2 kez** ustalık antrenmanı yapabilirsiniz (**Konoha=Ateş, Suna=Rüzgar, Kiri=Su, Kumo=Yıldırım, Iwa=Toprak** için **+%25 element sinerjisi**).

### 3 Dalgalı Köy Savunması (`DEFEND_VILLAGE`)
- `GENIN+` rütbe ve `ALLY+` itibar ile köy içinde `c_rank_village_defense` görevini kabul ederek (veya `SenseiScreen` içindeki **Köyü Savun** düğmesiyle) başlatılır.
- Katılımcı sayısı ve rütbeye göre ölçeklenen 3 dalga (Dalga 3: Rogue Kaptanı veya `JONIN+` için Akatsuki öncüsü), `ServerBossEvent` ilerleme çubuğu, aktif katkı şartı (`>= 1` öldürme veya `>= 20` hasar), squad paylaşımı ve **15 dk köy bekleme süresi** içerir.

## v1.5.0 Endgame: Aktif Bingo Avı, Son Vadi ve Akatsuki Lideri

- **Aktif Bingo Avı (`JONIN+`):** `BingoBookItem` ile **6 S-Rank kaçak hedeften** birini takip edin (`180–320` blok, yakınlık doğumu, `24000t` süre). `DEFEND_VILLAGE` Dalga 3 zaferi bonus istihbarat (`+6000t` + koordinat) verir. Hedeflerden `crimson_seal_fragment` düşer; 3 parça ile **`crimson_summoning_seal`** üretilir.
- **Son Vadi (`valley_of_the_end`):** End Portalı nadirliğinde anıt (`concentric_rings`: `32 / 3 / 128`). `HONORED+` Sensei tüccarından **`valley_seal_map`** (`200` chunk arama) edinin. `±48m` korumalı arenada (`6000t` bekleme) `valley_altar` bloğuna `crimson_summoning_seal` ile sağ tıklayın.
- **Akatsuki Lideri Bossu (3 Faz):** `1000..1750` HP, `135.0` tek-vuruş tavanı, `%66/%33` faz kalkanı (`40t`), su yürüyüşü, sıfır blok hasarı.
  - Faz I: Çakra çubuğu yaylımı ve telgraflı `Shinra` itmesi.
  - Faz II: Güdümlü `Banshō Ten'in` çekiş komboları ve 5'li çubuk yaylımı.
  - Faz III: Kesilebilir **`Chibaku Tensei`** (boss veya çekirdeğe `>= 90` hasar `40t` sersemletir).
- **Ödüller ve Başarımlar:** Garanti `chakra_relic_core`, `%50/%50` **`chakra_receiver_rod`** (tek parça `.obj` S-Rank silah) veya **`akatsuki_leader_cloak`** ve **5 köyde `+100` itibar** (`>= 50.0` katkı). Yeni başarımlar: `bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, `interrupt_chibaku`.
