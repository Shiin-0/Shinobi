# 2. Çakra, Stamina ve İlerleme Sistemi

Bu bölümde modun temel kaynak yönetimi olan Çakra ve Kondisyon (Stamina) matematiğini, 7 klanın farklarını, 6 rütbenin kazandırdığı pasif güçleri ve 15 görevi inceleyeceksiniz.

---

## Çakra ve Kondisyon (Stamina) Mekaniği

Moddaki tüm jutsular ve ninja hareketleri iki ana kaynaktan beslenir (`ShinobiConfig.java` varsayılan değerleri):

| Özellik | Çakra (Chakra) | Kondisyon (Stamina) |
| --- | --- | --- |
| **Başlangıç Kapasitesi** | `100.0` | `100.0` |
| **Maksimum Kapasite (Cap)** | `1000.0` | `800.0` |
| **Pasif Yenilenme** | `0.05 / tick` (**1.0 / saniye**) | `0.40 / tick` (**8.0 / saniye**) |
| **Seviye Başına Artış** | `+5.0` Maks Çakra | `+5.0` Maks Kondisyon |
| **EXP Kazanımı** | Harcanan Çakranın **%10'u** | Harcanan Kondisyonun **%10'u** |

> [!TIP]
> **100 Çakradan Fazla İsteyen Jutsular:** *Amaterasu* (`150`), *Shinra Tensei* (`160`), *Susanoo: Yoroi* (`140`) ve *Kirin* (`130`) gibi üst düzey teknikler başlangıçtaki `100` Çakra ile kullanılamaz. Önce **seviye atlayarak**, **rütbe yükselterek** (ör. Kage `+250`), **Uzumaki/Senju** klan bonuslarıyla veya **Kage Tören Şapkası** (`+60` Çakra) takarak kapasitenizi artırmalısınız.

---

## 7 Klan ve Özellikleri

`J` tuşuyla açılan Ninja Menüsü'ndeki **Klan** sekmesinden bir klan seçebilirsiniz. Her klanın kendine özgü pasif avantajları ve klan jutsuları vardır:

| Klan | Resmi Türkçe Adı | Pasif Bonuslar | Özel Klan Jutsuları | Kimler Seçmeli? |
| --- | --- | --- | --- | --- |
| `shinobi` | **Gezgin Shinobi** | **+%20 Ustalık Kazancı**, **-%10 Çakra Maliyeti** | Tüm genel/element jutsuları | Hızlı ustalık ve ekonomik çakra harcaması isteyen çok yönlü oyuncular. |
| `uchiha` | **Uchiha Klanı** | Ateş tarzı ustalığı, Göz Tekniği (Dōjutsu) yolu | *Sharingan*, *Tsukuyomi*, *Amaterasu*, *Susanoo*, *Susanoo: Yoroi*, *Rinnegan*, *Shinra Tensei* | Yüksek patlayıcı hasar, savunma zırhı (Susanoo) ve Dōjutsu sevenler. |
| `hyuga` | **Hyūga Klanı** | Nazik Yumruk darbe sanatı, Dōjutsu görüşü | *Byakugan*, *Hakke Kusho*, *Hakke Kaiten* | Yakın/orta menzil savunma, düşman tespiti ve alan itme isteyenler. |
| `uzumaki` | **Uzumaki Klanı** | **+%25 Maks Çakra**, **2× Çakra Yenilenmesi** | *Kongo Fusa* (Zincirler), *Chakra Ten'i* (Aktarım) | Hiç bitmeyen çakra havuzu ile sürekli ağır jutsu spam'lamak isteyenler. |
| `nara` | **Nara Klanı** | **+%30 Kondisyon Yenilenmesi** | *Kagemane* (Gölge Tutma), *Kage Kubishibari* (Gölge Boğma) | Düşmanları kilitleyip kontrol altına almayı (CC) seven taktiksel oyuncular. |
| `senju` | **Senju Klanı** | **+30 Maks Çakra**, **+30 Maks Kondisyon**, **Doğal Can Yenilenmesi** | *Mokuton: Shichuro* (Ağaç Hapishanesi), *Mokuton: Jukai Kotan* (Orman Doğumu) | Dayanıklılık, hayatta kalma ve alan kontrolü (Mokuton) arayanlar. |
| `kaguya` | **Kaguya Klanı** | **+%20 Yakın Dövüş Hasarı**, **%15 Hasar Direnci** | *Sawarabi no Mai* (Kemik Dansı), *Teshi Sendan* (Parmak Mermisi) | Tank gibi öne atılıp kılıç/kemik ile yakın dövüş oynamayı sevenler. |

---

## 6 Shinobi Rütbesi ve Terfi Şartları

Oynadıkça otomatik olarak rütbe atlarsınız. Her rütbe yalnızca unvan değil, ciddi **kalıcı fiziksel güçlendirmeler** kazandırır:

| Rütbe | Terfi Şartı | Ek Çakra | Ek Kondisyon | Hız | Zıplama | Güvenli Düşüş / Hasar Azaltma | Silahsız Hasar | Zırhsız Hasar Direnci |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| **Akademi Öğrencisi** | Başlangıç | `+0` | `+0` | `%0` | `+0.00` | `+0.0` / `%0` | `+0` | `%0` |
| **Genin** | **10** Jutsu kullan | `+25` | `+20` | `+%3` | `+0.02` | `+0.8` / `%12` | `+1` | `%8` |
| **Chūnin** | **25** Düşman öldür | `+60` | `+45` | `+%6` | `+0.04` | `+1.6` / `%24` | `+2` | `%15` |
| **Jōnin** | **75** Düşman öldür | `+110` | `+80` | `+%9` | `+0.06` | `+2.4` / `%35` | `+3` | `%22` |
| **ANBU** | **150** Düşman öldür | `+160` | `+110` | `+%12` | `+0.08` | `+3.2` / `%45` | `+4` | `%28` |
| **Kage** | **300** Düşman öldür | `+250` | `+160` | `+%15` | `+0.10` | `+4.0` / `%55` | `+5` | `%35` |

> [!NOTE]
> **Zırhsız Hasar Direnci:** Kage rütbesine ulaştığınızda üzerinizde zırh olmasa bile gelen hasarın **%35'ini** doğal olarak azaltırsınız ve ekstra `4` blok yüksekten hasarsız düşebilirsiniz!

---

## 15 Görev (Missions)

Görevleri **`J` → Görevler** sekmesinden veya köylerdeki **Görev Panosu** (*Mission Board*) bloğundan alabilirsiniz.

| Seviye | Gerekli Rütbe | Görev Adı | Hedef | Ödüller |
| --- | --- | --- | --- | --- |
| **D-Rütbe** | Akademi Öğrencisi | **Köy Çevresi Devriyesi** | 10 Düşman öldür | 25 XP, 2 Zümrüt |
| **C-Rütbe** | Genin | **Haydut Ninja Avı** | 5 Kaçak Ninja öldür | 60 XP, 4 Zümrüt |
| **C-Rütbe** | Genin | **Element Kombinasyonu Talimi** | 3 Element kombosu yap | 85 XP, 5 Zümrüt |
| **C-Rütbe** | Genin | **Gizli Köy Elçisi** | 1 Yapı/Köy ziyaret et | 75 XP, 1 Şinobi İzci Parşömeni, 4 Zümrüt |
| **B-Rütbe** | Chūnin | **Jutsu Ustalık Talimi** | 20 Jutsu kullan | 100 XP, 1 Boş Jutsu Parşömeni |
| **B-Rütbe** | Chūnin | **Ustalık Yolu** | 1 Jutsu'da tam Ustalık kazan | 140 XP, 1 Boş Jutsu Parşömeni |
| **B-Rütbe** | Chūnin | **Çağırma Anlaşması Tatbikatı** | 3 Çağırma (Kuchiyose) yap | 140 XP, 1 Çağırma Sözleşmesi Parşömeni, 6 Zümrüt |
| **A-Rütbe** | Jōnin | **Akatsuki Keşfi** | 2 Akatsuki Ninjası öldür | 200 XP, 1 Boş Jutsu Parşömeni, 8 Zümrüt |
| **A-Rütbe** | Jōnin | **Arena Şampiyonu Düellosu** | 1 Chūnin Şampiyonu yen | 260 XP, 1 Boş Jutsu Parşömeni, 10 Zümrüt |
| **A-Rütbe** | Jōnin | **Bingo Kitabı Ödül Avı** | 1 Bingo hedefi öldür | 260 XP, 10 Zümrüt, 1 Boş Jutsu Parşömeni |
| **S-Rütbe** | Jōnin | **Akatsuki Ödül Avı** | 5 Akatsuki Ninjası öldür | 450 XP, 2 Boş Jutsu Parşömeni, 16 Zümrüt |
| **S-Rütbe** | Jōnin | **Bilge Sınavı** | 1 Boss yen (Kurbağa Bilge) | 500 XP, 2 Boş Jutsu Parşömeni, 16 Zümrüt |
| **ANBU** | ANBU | **Gizli Akatsuki Temizliği** | 4 Akatsuki Ninjası öldür | 420 XP, 2 Boş Jutsu Parşömeni, 14 Zümrüt |
| **ANBU** | ANBU | **Stratejik Bölge Keşfi** | 3 Yapı ziyaret et | 380 XP, 2 Şinobi İzci Parşömeni, 12 Zümrüt |
| **Kage** | Kage | **Şinobi Barışının Koruyucusu** | 2 Boss yen | 750 XP, **1 Klan Yeniden Doğuş Parşömeni**, 24 Zümrüt |

---

**Önceki Bölüm:** [← 1. Kurulum ve İlk 10 Dakika](01-kurulum-ve-baslangic.md) | **Sonraki Bölüm:** [3. Jutsular ve Savaş Sistemi →](03-jutsular-ve-savas.md)
