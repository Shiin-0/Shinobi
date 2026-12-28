# 6. Komutlar, Ayarlar ve Sıkça Sorulan Sorular (SSS)

Bu bölüm sunucu yöneticileri, tek oyunculu test yapanlar ve yeni başlayanların en sık sorduğu sorular için hazırlanmıştır.

---

## Yönetici (OP) Komutları

Aşağıdaki `/shinobi` alt komutları yönetici (Gamemaster / OP seviye 2+) yetkisi gerektirir (`squad` ve `duel` alt komutları ise tüm oyunculara açıktır):

| Komut | Açıklama |
| --- | --- |
| `/shinobi stats [hedef]` | Oyuncunun klan, rütbe, çakra, kondisyon ve istatistik özetini gösterir. |
| `/shinobi chakra <get\|set\|add\|max> [miktar] [hedef]` | Çakra değerini okur, ayarlar, ekler veya maksimuma çıkarır. |
| `/shinobi stamina <get\|set\|add\|max> [miktar] [hedef]` | Kondisyon (Stamina) değerini yönetir. |
| `/shinobi clan <list\|get\|set\|unlock> [klan] [hedef]` | Klan listeler, atar veya mühürlü klan kilidini açar (`unlock`). |
| `/shinobi rank <list\|get\|set> [rütbe] [hedef]` | Shinobi rütbesini görüntüler veya değiştirir. |
| `/shinobi jutsu <list\|cast\|unlock\|lock> <jutsuId\|all> [hedef]` | Belirli bir jutsuyu veya tümünü (`all`) açar, kilitler ya da kullanır. |
| `/shinobi mastery <get\|set\|add> <hedef> <jutsu> [miktar]` | Jutsu ustalık puanını düzenler. |
| `/shinobi mission <assign\|complete\|reset\|abandon> [hedef] [görevId]` | Oyuncuya görev atar, tamamlar, sıfırlar veya iptal eder (`abandon`). |
| `/shinobi reset [hedef]` | Oyuncunun tüm Shinobi ilerlemesini sıfırlar. |

## Oyuncu Komutları (OP Gerektirmez)

Tüm oyuncular **Squad (Takım)** ve **PvP Düello** komutlarını doğrudan kullanabilir veya `Ninja Menüsü` içindeki **Takım (Squad)** sekmesinden yönetebilir:

| Komut | Açıklama |
| --- | --- |
| `/shinobi squad create <isim>` | Yeni bir takım oluşturur (varsayılan maks. `4` üye). |
| `/shinobi squad invite <oyuncu>` | Oyuncuyu takımınıza davet eder (GUI'de lider için `EditBox` + **Davet Et**). |
| `/shinobi squad accept \| decline` | Bekleyen takım davetini kabul eder veya reddeder. |
| `/shinobi squad leave \| disband` | Takımdan ayrılır veya lider olarak takımı dağıtır. |
| `/shinobi squad kick <oyuncu>` | Takım üyesini çıkarır (GUI'de üye satırındaki **`✕`** butonu). |
| `/shinobi squad friendlyfire <on\|off>` | Takım içi dost ateşini açıp kapatır (varsayılan kapalı). |
| `/shinobi squad share` | Aktif görevinizi yakın (`64` blok) takım arkadaşlarınızla paylaşır. |
| `/shinobi squad info` | Takım adı, üye sayısı ve dost ateşi durumunu gösterir. |
| `/shinobi duel challenge <oyuncu>` | Ölümcül olmayan 1v1 arena düellosu teklif eder (`1 HP`'de biter, eşya kaybı yok). |
| `/shinobi duel exam <oyuncu>` | İki uygun **Genin** oyuncu arasında çok oyunculu Chūnin Sınavı düellosu başlatır. |
| `/shinobi duel accept \| decline \| forfeit` | Düello davetini kabul/reddeder veya aktif düellodan çekilir. |

> **Arena Sınırı & Uyumluluk:** Düello sırasında yalnızca iki düellocunun gördüğü parçacık halkası arena yarıçapını (`duelArenaRadius`, varsayılan `32` blok) işaretler; sınıra `4` blok kala kırmızıya döner. Ayrıca tüm alın koruyucular ve ANBU maskeleri **Curios/Accessories** yuvalarıyla, silahlar **Better Combat** ile uyumludur; **Jade/WTHIT** kurulu değilse yerleşik **Hedef Bilgi HUD'u** otomatik devreye girer.

---

## Oyun Kuralı (GameRule) ve Yapılandırma (Config)

### Jutsu Çevre Hasarını Kapatma (Griefing Koruması)
Jutsuların, Patlayıcı Kunai'lerin ve Kağıt Bombaların blokları kırmasını istemiyorsanız şu komutu kullanın:
```mcfunction
/gamerule shinobi:naruto_jutsu_griefing false
```
*(Varsayılan değer `true` olarak gelir.)*

### Önemli Config Seçenekleri (`ShinobiConfig.java`)
- **Sunucu Ayarları:** Başlangıç/maksimum çakra ve kondisyon sınırları, pasif yenilenme hızları, su üstünde yürüme hızı, Kawarimi ustalık ölçeklemesi, element kombo çarpanları, Amaterasu yanma süresi, jutsu/patlayıcı kunai/kağıt bomba blok hasarı, kullanım gecikmesi ve küresel aktif klon limiti (`maxGlobalActiveClones`, varsayılan `64`, aralık `8–512`).
- **İstemci (Görsel) Ayarları:**
  - `chakraBarDesign`: Çakra/Kondisyon barı tasarım stili.
  - `autoHideHud` & `hudFadeDelayTicks`: Barlar doluyken HUD'un otomatik gizlenmesi (varsayılan `autoHideHud = false`, `hudFadeDelayTicks = 100` tick = `5 sn`).
  - `cameraShakeMultiplier`: Güçlü jutsu ve patlamalarda kamera sarsıntı şiddeti.

---

## Sıkça Sorulan Sorular (SSS)

### 1. Klanımı yanlış seçtim, nasıl değiştirebilirim?
Normal şartlarda klanlar mühürlenir. Değiştirmek için iki yol vardır:
- Hayatta kalma modunda **Kage: Şinobi Barışının Koruyucusu** görevini tamamlayarak **Klan Yeniden Doğuş Parşömeni** (*Clan Rebirth Scroll*) kazanıp sağ tıklayın.
- Yönetici yetkiniz varsa `/shinobi clan unlock <oyuncu>` komutunu kullanın.

### 2. Bazı jutsuları neden kullanamıyorum (ör. Amaterasu, Kirin, Shinra Tensei)?
Bu jutsular `100`'den fazla çakra ister (*Kirin* `130`, *Susanoo: Yoroi* `140`, *Amaterasu* `150`, *Shinra Tensei* `160`). Başlangıç çakranız `100` olduğu için önce **Eğitim Kuklası** ve diğer jutsularla seviye atlayarak, rütbe yükselterek veya **Kage Şapkası (`+60`)** takarak maksimum çakranızı yükseltmelisiniz.

### 3. Bilge Modu (Sennin Modo) nasıl açılır?
**Myōbokuzan Tapınağı** yapısını bulun ve içerideki **Kurbağa Bilge Sınav Ustası** (*Sage Trial Boss*) boss'unu yenin.

### 4. Çakra ve Kondisyon barlarım ekrandan kayboldu, hata mı var?
Varsayılan olarak `autoHideHud` **kapalıdır (`false`)**. Bu seçeneği istemci ayarlarından açtıysanız ve barlarınız tamamen doluysa/savaşta değilseniz HUD **`5 saniye` (`100 tick`)** sonra otomatik gizlenir. Herhangi bir jutsu kullandığınızda veya **`C`** ile çakra doldurduğunuzda geri gelir.

### 5. El içi jutsular (Rasengan, Chidori) nasıl vurulur?
`V` ile çarktan seçip `R` ile elinizde oluşturun, ardından hedefe yaklaşarak **`R`** tuşuna basın veya yakın dövüş darbesi indirin.

---

**Önceki Bölüm:** [← 5. Dünya Yapıları, NPC'ler ve Bosslar](05-dunya-yapilar-ve-bosslar.md) | **Ana Sayfa:** [Rehber İndeksi](README.md)

## v1.2 İstemci Ayarları
- `showElementalComboHud` (varsayılan: `true`): Element komboları tetiklendiğinde üst-orta kompakt bildirim kartını gösterir.
- `enableHandSealRhythm` (varsayılan: `true`): El mührü ritmiyle senkronize tepkisel birinci şahıs chakra nabzını gösterir.


## Yaşayan Köyler (`v1.3`) Komutları, Ayarları ve SSS

- **OP Seviye 2 Komut:** `/shinobi reputation <player> <village> <get|set|add> [amount]` — belirtilen oyuncunun 5 Büyük Shinobi Köyü itibar puanını (`-100..+1000`) görüntüler veya değiştirir.
- **İstemci Ayarı:** `showVillageEntryBanner` (varsayılan `true`) — köye girildiğinde üst-orta alanda görünen minimalist köy giriş bildirimini açıp kapatır.
- **SSS — Eski dünyalarda Sensei neden görünmüyor?** Eski kayıtlarda üretilmiş bir Shinobi köyündeki `MissionBoardBlock` ile etkileşime geçtiğinizde (yakında baskın yoksa) `VillageSenseiAnchorHelper` meydanda otomatik olarak 1 adet Sensei oluşturur.
- **SSS — `Hostile` (`< 0`) itibarından nasıl çıkılır?** İlgili köyün 32 blok çevresinde `RogueNinjaEntity` veya `AkatsukiNinjaEntity` yenerek itibarınızı tekrar `0` (`Outsider`) ve üstüne çıkarabilirsiniz.


### Ek OP Seviye 2 Yönetim Komutları
- `/shinobi nature <player> <get|set|reset> [fire|water|earth|wind|lightning]` — oyuncunun çakra doğasını ve keşfedilme durumunu görüntüler, ayarlar veya sıfırlar.
- `/shinobi contract <player> <get|set|reset> [ninken|toad|snake|slug]` — oyuncunun çağırma sözleşmesini görüntüler, ayarlar veya varsayılana (`ninken`) sıfırlar.
- `/shinobi cooldown clear <player> [all|jutsu|mission|ambush|training]` — belirtilen (veya tüm) bekleme sürelerini temizler.
- `/shinobi defense <status|stop|clearcooldown> [konoha|suna|kiri|kumo|iwa]` — aktif Köy Savunmalarını listeler, durdurur veya 15 dk bekleme süresini sıfırlar.
