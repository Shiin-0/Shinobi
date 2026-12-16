# 1. Kurulum ve İlk 10 Dakika

Bu bölümde modu doğru şekilde kurmayı, oyuna girdiğiniz ilk dakikalarda yapmanız gerekenleri ve tüm temel kontrolleri öğreneceksiniz.

---

## Kurulum ve Gereksinimler

Modun sorunsuz çalışması için aşağıdaki sürümlerin eksiksiz kurulu olması gerekir:

| Bileşen | Gerekli Sürüm | Notlar |
| --- | --- | --- |
| **Minecraft** | `26.3` | Yalnızca 26.3 sürümü desteklenir. |
| **Mod Yükleyici** | **NeoForge** `26.3.0.83+` | Forge veya Fabric ile çalışmaz. |
| **Java** | `JDK 25` | Sunucu ve istemci için gereklidir. |

---

## Kontroller ve Tuş Atamaları

Tüm mod tuşları varsayılan olarak aşağıdaki gibidir ve Minecraft **Kontroller → Tuş Atamaları → `Naruto Mod`** kategorisinden özelleştirilebilir:

1. **`J` — Ninja Menüsü (`naruto.keys.ninja_menu`)**
   - 4 sekmeli ana arayüzü açar: **Profil**, **Klan**, **Jutsu** ve **Görevler**.
   - Çakra/Kondisyon seviyenizi, rütbe terfi ilerlemenizi ve açtığınız jutsuları buradan takip edersiniz.
2. **`V` — Jutsu Çarkı (`naruto.keys.jutsu_wheel`)**
   - Tuşu **basılı tutun**, farenizi 8 slottan birinin üzerine getirin ve **`V` tuşunu bırakın**.
   - Seçtiğiniz jutsu aktif slota yerleşir. (Çark slotlarını `J` menüsündeki **Jutsu** sekmesinden düzenleyebilirsiniz.)
3. **`R` — Seçili Jutsuyu Kullan (`naruto.keys.use_jutsu`)**
   - Çarkta seçili olan jutsuyu ateşler veya odaklar.
   - **El İçi Jutsular:** *Rasengan*, *Chidori* veya *Chakura no Mesu* gibi elde taşınan jutsular etkinken **`R`** tuşuna basmak (veya hedefe vurmak) yakın dövüş darbesini tetikler.
4. **`C` — Çakra Doldur (`naruto.keys.chakra_charge`)**
   - Basılı tuttuğunuz sürece **Chakra Kyuin** tekniği ile çakranızı hızla doldurursunuz.
   - Savaş dışında veya güvenli bir anda çakranızı hızlıca yenilemek için idealdir.
5. **`B` — Su Üstünde Yürüme Aç/Kapat (`naruto.keys.water_walk`)**
   - `2.0` Çakra harcayarak **Suimen Hoko** modunu açar veya kapatır.
   - Açıkken su bloklarının üzerinde batmadan yürüyebilir ve koşabilirsiniz.
6. **`X` — Ninja Sıçraması (`naruto.keys.leap`)**
   - `10.0` Kondisyon (Stamina) harcayarak **Choyaku** yapar; baktığınız yöne doğru yüksek ve hızlı bir atlayış gerçekleştirirsiniz.
   - Kaçış, çatıya tırmanma ve arazi aşma için temel hareket aracıdır.
7. **`G` — Göz Tekniği / Dōjutsu (`naruto.keys.dojutsu`)**
   - Açtığınız göz teknikleri (*Sharingan*, *Byakugan*, *Rinnegan*) arasında geçiş yapar.
   - **`Shift + G`:** Mevcut Dōjutsu'nuzu doğrudan açıp kapatır.

---

## İlk 10 Dakika: Hayatta Kalma Rehberi

Yeni bir hayatta kalma dünyasına girdiğinizde sırasıyla şu adımları izleyin:

### 1. Klanınızı Seçin (`J` Tuşu)
Oyuna **Akademi Öğrencisi** rütbesiyle başlarsınız. İlk iş olarak **`J`** tuşuna basın ve **Klan** sekmesine geçin.
- Başlangıçta 7 klandan birini seçebilirsiniz (*Gezgin Shinobi, Uchiha, Hyūga, Uzumaki, Nara, Senju, Kaguya*).
- > [!WARNING]
  > Seçtiğiniz klan **kalıcı olarak mühürlenir**! İleride değiştirmek isterseniz nadir bulunan **Klan Yeniden Doğuş Parşömeni** (*Clan Rebirth Scroll*) kullanmanız veya yöneticiden `/shinobi clan unlock` istemeniz gerekir.
- Hangi klanın oyun tarzınıza uyduğunu görmek için [Bölüm 2: Klanlar](02-chakra-stamina-ve-ilerleme.md#7-klan-ve-ozellikleri) tablosuna göz atın.

### 2. Temel Kaynakları Toplayın
Klasik Minecraft başlangıcını (odun, taş, demir, yemek) yaparken şu eşyalara öncelik verin:
- **Demir + Lapis Lazuli + Ametist Parçası:** Şekilsiz üretim ile **Çakra İletken Metal** (*Chakra Metal*) elde edin (veya yer altında *Çakra Metali Cevheri* kazın).
- **Kunai & Shuriken:** Erken oyunda ok/yay yerine çok hızlı menzilli silah olarak üretin.
- **Shinobi Eğitim Kuklası:** 1 Deri, 2 Çubuk, 1 Saman Balyası ve 1 Meşe Tahtası ile hemen bir eğitim kuklası yapıp üssünüze koyun.

### 3. Eğitim Kuklası ile Güçlenin
**Shinobi Eğitim Kuklası** (*Training Dummy*), yeni başlayanların en büyük dostudur:
- Kuklaya jutsularla veya silahlarla vurduğunuzda **tehlikesizce Çakra/Kondisyon EXP'si** ve **Jutsu Ustalığı** kazanırsınız.
- Başlangıçtaki `100` Çakra kapasiteniz güçlü jutsular için yetmeyecektir; jutsuları tekrar tekrar kullanarak seviye atlayıp maksimum çakranızı kalıcı olarak artırın.

### 4. İlk Rütbenizi Alın: Genin
- Herhangi bir jutsuyu toplam **10 kez** kullandığınızda otomatik olarak **Genin** rütbesine terfi edersiniz (`+25` Çakra, `+20` Kondisyon, hız ve düşme direnci).
- Genin olduktan sonra **D-Rütbe** ve **C-Rütbe** görevlerini yapmaya başlayabilir, Uchiha/Hyūga iseniz **Sharingan** / **Byakugan** göz tekniklerini açabilirsiniz.

### 5. HUD (Gösterge) Davranışını Tanıyın
Ekranın köşesinde **Çakra (Mavi)** ve **Kondisyon (Sarı/Yeşil)** barlarını göreceksiniz:
- Savaş dışındaysanız ve barlarınız tamamen doluysa, HUD **3 saniye (60 tick)** sonra ekranı temiz tutmak için otomatik olarak gizlenir.
- Herhangi bir jutsu kullandığınızda veya hasar aldığınızda anında tekrar görünür.

---

**Sonraki Bölüm:** [2. Çakra, Stamina ve İlerleme →](02-chakra-stamina-ve-ilerleme.md)
