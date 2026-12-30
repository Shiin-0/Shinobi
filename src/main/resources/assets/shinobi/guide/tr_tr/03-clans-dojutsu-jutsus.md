# Klanlar, Dojutsu ve Jutsular

## El Mühürleri ve Kullanım
- Ayrı bir manuel el mührü kombinasyonu yoktur. `{{key:key.shinobi.jutsu_wheel}}` ile jutsu seçip `{{key:key.shinobi.use_jutsu}}` tuşuna bastığınızda **3 aşamalı otomatik el mührü** sesi ve efekti oynatılır.

## Aktif Klanlar (7)
| Klan | Öne Çıkan Yetenek / Bonus |
| --- | --- |
| Gezgin Shinobi | +%20 ustalık kazanımı |
| Uchiha Klanı | Sharingan, Mangekyō (Amaterasu, Tsukuyomi, Susanoo), Rinnegan |
| Hyūga Klanı | Byakugan, Hakke Kusho, Hakke Kaiten |
| Uzumaki Klanı | Adamantine Chains |
| Nara Klanı | Shadow Possession, Shadow Strangle |
| Senju Klanı | Wood Prison, Deep Forest Emergence |
| Kaguya Klanı | Bone Dance, Digital Shrapnel |

## Aktif Dojutsu Teknikleri (`{{key:key.shinobi.dojutsu}}`)
Aynı anda tek bir göz tekniği aktif olur; `{{key:key.shinobi.dojutsu}}` ile sıradakine geçersiniz:
- **Sharingan (Uchiha):** 4 ustalık aşaması (`0` / `200` / `450` / `700`). Kaçınma şansı %12 → %20 → %28 → %35 artar; gece görüşü, hız, güç ve çevredeki düşmanlara yavaşlatma/zayıflık aurası sağlar.
- **Byakugan (Hyūga, Genin+):** 30 blok yarıçapında duvar arkası hedef tespiti (Parlama) verir. Yakın dövüşte Nazik Yumruk rakibin çakra yenilenmesini **5 saniye** kilitler.
- **Rinnegan (Uchiha, Kage):** Kage rütbesi, Mangekyō (700+ Sharingan ustalığı), Zırhlı Susanoo (350+ ustalık), 3+ Boss ve 1+ S-Rütbe görev gerekir. Element çakra maliyetini düşürür, mermi emme (Preta Yolu: %35 hasar azaltma, ×3 çakraya dönüşüm) ve Shinra Tensei açar.

## Tüm Aktif Yetenekler (48)
- **Yardımcı (3):** Çakra Sıçrayışı, Su/Duvar Yürüyüşü, Çakra Toplama.
- **Temel (5):** Fireball, Kawarimi, Rasengan, Chidori, **Kage Bunshin**.
- **Element Jutsuları (11):** **Suiton: Teppodama**, Wind Breaker, Mud Wall, Earth Dragon Bullet, Vacuum Spheres, Stone Spikes, Water Dragon, Phoenix Flower, Chidori Stream, Ash Pile Burning, Water Encampment Wall.
- **Tıbbi (2):** Mystical Palm, Chakra Scalpel.
- **Dojutsu (3):** Sharingan, Byakugan, Rinnegan.
- **İleri / Yasaklı (15):** Amaterasu, Susanoo Ribcage, Eight Gates, Eight Gates Death, Kirin, Wood Prison, Bone Dance, Shadow Possession, Rasenshuriken, Tsukuyomi, Hakke Kusho, Adamantine Chains, Summoning, Hiraishin, Sage Mode.
- **Klan / ANBU / Kage (9):** Hakke Kaiten, Shadow Strangle, Deep Forest Emergence, Chakra Transfer, Digital Shrapnel, Hiraishin Level Two, Byakugo Seal, Armored Susanoo, Shinra Tensei.

### Yenilenen Suiton: Teppodama (Su Mermisi)
- **Bedel:** 25.0 Çakra | **Bekleme:** 5s | **Temel Hasar:** 12.0
- Havada büyüyen ağır bir su mermisi fırlatır (`3.2` blok sıçrama alanı, %65 alan hasarı ve geri savurma).
- 2 blok içindeki normal ateşi söndürür (Amaterasu sönmez), **blok kırmaz**, ustalıkla hızı ve menzili artar.
## Görsel Jutsu Ağacı (`JutsuTab`)
- **3 Kategori:** `Elemental`, `Klan` ve `Temel ve Özel` sekmeleri tüm 48 yeteneği önkoşul çizgileri ve ustalık göstergeleriyle (`T1`–`T5`) düzenler.
- **Hızlı Loadout:** Maliyet, bekleme süresi ve gereksinimleri görmek için bir düğüm seç; `#1`–`#8` slotlarına tıkla (veya açık düğüme sağ tıkla) ve anında ata/çıkar.
- **Klan Filtresi:** `Tüm Klanlar` (kendi klanın en üstte vurgulu) ve `Klanım` görünümü arasında geçiş yap.

## Element Komboları (8) ve HUD
- Etkileşimler tetiklendiğinde üst-ortada minimalist bir **Element Kombo HUD** rozeti, partikül ve katmanlı ses vurgusu görünür:
  - **Su + Yıldırım:** ×1.25 hasar + Yavaşlık II
  - **Toprak + Yıldırım:** Çamur Duvarı arkasında ×0.85 topraklama
  - **Rüzgar + Ateş:** ×1.35 hız ve patlama yarıçapı
  - **Ateş + Toprak:** ×1.35 erimiş hasar
  - **Ateş + Su:** Havada çarpışma → kör edici Buhar Bulutu
  - **Rüzgar + Su:** 5m itmeli Sis Dalgası + Yavaşlık I
  - **Toprak + Su:** Çamur Bataklığı (Yavaşlık II)
  - **Ateş + Kül Bulutu:** Zincirleme Kül Patlaması
- **Anti-Farm Ödüller:** Kombo türü başına 4s (80t) bekleme süresi. Düşman isabeti **+5.0 Chakra XP** ve **+2 ustalık**; çevresel tetikleme yalnızca **+1.5 Chakra XP** verir.

## Çağırma Sözleşmesi Sinerjileri (4)
- **Kurbağa (`toad`):** Darbe düşmanları yağla kaplar (**+%25 ateş hasarı**, maks. **+8.0**, tek seferlik + 3s yanma).
- **Yılan (`snake`):** Zehir açık verir (5s boyunca **×1.18** sahip yakın dövüş hasarı).
- **Sümüklüböcek (`slug`):** İyileştirme Nabzı sahibine **+8 CP** (takım arkadaşlarına **+5 CP**) ve 4s **×1.25** pasif chakra yenilenmesi verir.
- **Ninken (`ninken`):** Saldırıları avı işaretler (6s **Parlama** + sahibinden **×1.15** hasar).

## v1.5.0 Rinnegan Deva Yolu Merdiveni (**56/56** Ustalık Ölçeklemesi)

Toplam **56 jutsunun tamamı** **T1–T5 ustalık kademelerinde** ölçeklenir. **Rinnegan** açıldıktan sonra (`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`) paylaşımlı `100t` (5s) kilitle şu sıra açılır:
- **`shinra`:** Yıkımsız itme (`7.5→11.5m`) ve mermi saptırma (`1.25×→1.65×`).
- **`bansho_tenin`:** 10t güdümlü çekim (`22→34m`, `2→4` ikincil hedef).
- **`shinra_tensei`:** `shinra` + `bansho_tenin` (`T3+`) gerektirir.
- **`chibaku_tensei`:** `shinra_tensei` (`T4+`) + `interrupt_chibaku` gerektirir; `78.0` taban hasar, hibrit gerçek-blok meteoru (`6→15m` çap), `chibakuBreakBlocks` sunucu configi (varsayılan `false`).
