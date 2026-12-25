# Shinobi Hareketleri ve Gölge Klonları

## Çakra Sıçrayışı (`{{key:key.shinobi.leap}}`)
- **Rütbe:** Akademi Öğrencisi | **Bedel:** 10.0 Stamina | **Bekleme:** Yok
- Sağlam zemindeyken baktığınız yöne doğru yüksek ve uzun bir sıçrayış yapar. Ustalık arttıkça sıçrayış gücü artar ve stamina bedeli düşer.

## Su Yürüyüşü (`{{key:key.shinobi.water_walk}}`)
- **Oyuncu Kullanımı:** Açıkken su yüzeyinde koşabilir ve savaşabilirsiniz. Su altındaysanız yukarı itilirsiniz (`1.0` çakra/tick). Yüzeyde sabit maliyet `0.12` çakra/tick'tir.
- **Suya Dalma:** `Shift` (Eğilme) tuşunu basılı tutarak geçici olarak yüzebilir/dalabilirsiniz.
- **NPC Su Yürüyüşü:** Gölge klonları, köy ninjaları, kaçak ninjalar, Akatsuki ninjaları ve bosslar da su üzerinde yürüyüp savaşabilir.

## 360° Duvar Yürüyüşü (Ki Nobori)
- Su Yürüyüşü ile **aynı `{{key:key.shinobi.water_walk}}` anahtarını** kullanır.
- Eğilmiyorken ve suda değilken düz bir duvara dokunduğunuzda otomatik devreye girer (`0.14` çakra/tick).
- **Kontroller:** `W`/`A`/`S`/`D` ve kamera yönüyle yukarı, aşağı, sağa, sola ve çapraz yürüyebilirsiniz. Tuşları bırakınca duvara sabit tutunursunuz.
- **Tepeden Çıkış:** Duvarın üst kenarında ileri basınca otomatik üste atlar.
- **Ayrılma:** `Shift` tuşuna basın veya duvardan uzağa bakıp ileri yürüyün.
- **Duvar Sıçrayışı:** Duvara tutunurken `Space` tuşuna basın (`6.0` Stamina, `0.5s` bekleme).

## Kage Bunshin (Gölge Klonu)
- **Rütbe:** Chūnin (parşömen gerekir) | **Bedel:** 30.0 Çakra | **Bekleme:** 12s
- **Ustalık Ölçeklemesi:**
  - **0–99:** 1 klon, 20s süre
  - **100–299:** 2 klon, 30s süre
  - **300–699:** 4 klon, 45s süre (250+ ustalıklı temel jutsuları kullanır)
  - **700+:** 8 klon, 60s süre (daha kısa bekleme)
- Klonlar aktif Sharingan, Sekiz Kapı, Bilge Modu ve Susanoo biçimlerini kopyalar.

### Taktik Komutlar (Aktif 3 Mod)
Kendi klonlarınızdan herhangi birine **`Shift + Sağ Tık`** yaparak **64 blok** içindeki tüm klonlarınızı sıradaki moda geçirirsiniz:
1. **Takip Et:** Sahibini takip eder ve hedeflere saldırır.
2. **Devriye:** Çevrede devriye gezer ve tehditlere müdahale eder.
3. **Sabit Kal:** Bulunduğu blok konumunda bekleyip bölgeyi korur.

## Çift Zıplama (Double Jump)
- **Bedel:** `16.0` Stamina (ayarlanabilir) | **Limit:** Havada 1 ekstra zıplama hakkı
- Havadayken **`Space`** tuşunu bırakıp tekrar basarak kısa yönlü ek zıplama yapabilirsiniz. Yere inildiğinde veya duvara tutunulduğunda hak yenilenir.
- Yaratıcı uçuş, İzleyici modu, Elytra süzülmesi, yüzme, merdiven/sarmaşık tırmanma, binek üstü veya duvara yapışıkken devre dışıdır.
