# Shinobi Kapsamlı Oyuncu Rehberi

**Shinobi**'a hoş geldiniz! Bu rehber, moda **hiçbir ön bilgisi olmayan** oyuncular için sıfırdan başlayarak **Akademi Öğrencisi** rütbesinden **Kage** seviyesine kadar tüm sistemleri, mekanikleri, tarifleri ve boss savaşlarını adım adım anlatmak üzere hazırlanmıştır.

> **Sürüm Bilgisi:** Minecraft `26.3` · NeoForge `26.3.0.83+` · Mod Sürümü `1.1.0`
>
> **Not:** Oyun içi rehberin tek ve güncel kaynağı `src/main/resources/assets/shinobi/guide/` (8 dil) klasörüdür. Bu klasördeki Markdown dosyaları referans amaçlıdır ve mod JAR'ına paketlenmez.

---

## İçindekiler

| Bölüm | Konu | İçerik Özeti |
| --- | --- | --- |
| **1** | [Kurulum ve İlk 10 Dakika](01-kurulum-ve-baslangic.md) | Gereksinimler, ilk dünya girişi, temel kontroller (`V`, `R`, `C`, `B`, `X`, `J`, `G`) ve risksiz Eğitim Kuklası başlangıcı. |
| **2** | [Çakra, Stamina ve İlerleme](02-chakra-stamina-ve-ilerleme.md) | Çakra/Kondisyon matematiği, 7 Klan karşılaştırması, 6 Shinobi Rütbesi ve 15 Görev (D-Rank → Kage). |
| **3** | [Jutsular ve Savaş Sistemi](03-jutsular-ve-savas.md) | Jutsu Çarkı, 48 Jutsunun tam listesi, Ustalık (Mastery), Element kombinasyonları ve 4 Kuchiyose çağırması. |
| **4** | [Eşyalar, Silahlar, Zırhlar ve Tarifler](04-esya-silah-zirh-ve-tarifler.md) | Çakra Metali, 14 silah, tüketilebilirler, parşömenler, kademeli zırhlar, 16 blok ve ASCII 3×3 crafting tarifleri. |
| **5** | [Dünya Yapıları, NPC'ler ve Bosslar](05-dunya-yapilar-ve-bosslar.md) | 5 Büyük Köy, 5 Özel Yapı, köy tüccarları, kaçak ninjalar ve 4 Boss savaş taktikleri. |
| **6** | [Komutlar, Ayarlar ve SSS](06-komutlar-ayarlar-ve-sss.md) | `/shinobi` yönetici komutları, `/gamerule`, sunucu/istemci yapılandırmaları ve Sıkça Sorulan Sorular. |

---

## Yeni Oyuncu İlerleme Akışı

Moda başladığınızda izlemeniz gereken en verimli yol aşağıdaki gibidir:

```mermaid
flowchart TD
    Start["Dünyaya Giriş<br/>(Akademi Öğrencisi)"] --> Menu["J Tuşu: Ninja Menüsü<br/>7 Klandan Birini Seç"]
    Menu --> Dummy["Shinobi Eğitim Kuklası Üret<br/>Çakra & Kondisyon EXP Kas"]
    Dummy --> Genin["10 Jutsu Kullan → Genin Rütbesi<br/>Dōjutsu (G) & C-Rütbe Görevler"]
    Genin --> Scroll["Boş Jutsu Parşömeni / Köy Keşfi<br/>Rasengan, Chidori, Kage Bunshin Aç"]
    Scroll --> Mid["25–150 Düşman → Chūnin / Jōnin / ANBU<br/>8 Kapı & İleri Düzey Görevler"]
    Mid --> Boss["Myōbokuzan / Uchiha Mabedi / Akatsuki<br/>Kurbağa Bilge → Bilge Modu Aç"]
    Boss --> Kage["300 Düşman → Kage Rütbesi<br/>Kage Tören Şapkası & Dünya Barışı"]
```

---

## Hızlı Tuş Referansı

Oyuna girer girmez bilmeniz gereken 7 temel tuş (`ESC → Ayarlar → Kontroller → Naruto Mod` altından değiştirilebilir):

| Tuş | İşlev | Kısa Açıklama |
| --- | --- | --- |
| **`J`** | **Ninja Menüsü** | Profil, Klan seçimi, Jutsu ağacı ve Görevler sekmesini açar. |
| **`V`** | **Jutsu Çarkı** *(Basılı Tut)* | 8 slotlu Jutsu çarkını açar; fareyle seçip bırakarak donanırsınız. |
| **`R`** | **Seçili Jutsuyu Kullan** | Çarkta seçili jutsuyu etkinleştirir veya el içi jutsuyla yakın vuruş yapar. |
| **`C`** | **Çakra Doldur** *(Basılı Tut)* | Hızlıca Çakra yeniler (hareketsizken en verimlidir). |
| **`X`** | **Ninja Sıçraması (Choyaku)** | `10` Kondisyon harcayarak ileri/yukarı yüksek atlayış yapar. |
| **`B`** | **Su Üstünde Yürüme** | `2` Çakra karşılığında su yüzeyinde yürüme modunu açar/kapatır. |
| **`G`** | **Göz Tekniği (Dōjutsu)** | Sharingan / Byakugan / Rinnegan arasında geçiş yapar (`Shift+G` direkt açar/kapatır). |

---

> [!TIP]
> **İlk Adım:** Hemen [Bölüm 1: Kurulum ve İlk 10 Dakika](01-kurulum-ve-baslangic.md) sayfasına geçerek ilk dünyanızda ne yapmanız gerektiğini öğrenin.
