# 3. Jutsular ve Savaş Sistemi

`Shinobi`, JSON tabanlı veri odaklı **48 farklı jutsu** içerir. Bu bölümde Jutsu Çarkını kullanmayı, Ustalık (Mastery) mekaniğini, element kombolarını ve tüm jutsuların istatistiklerini bulacaksınız.

---

## Jutsu Çarkı, Ustalık ve Parşömen Sistemi

1. **Çark (`V` Tuşu):** `V` tuşuna basılı tutup 8 slottan birini seçin, bırakın ve **`R`** ile kullanın. Slot atamalarını **`J` → Jutsu** sekmesinden düzenleyebilirsiniz.
2. **Parşömenle Açılan Jutsular:** Bazı güçlü jutsular başlangıçta kilitlidir ve **Jutsu Parşömeni** (*Jutsu Scroll*) sağ tıklanarak açılır:
   - *Rasengan*, *Chidori*, *Kage Bunshin*, *Kirin*, *Hachimon Tonko* (8 Kapı — ayrıca **Jōnin+** rütbesi gerektirir), *Futon: Rasenshuriken*, *Doton: Doryuso*, *Suiton: Suiryudan*, *Raiton: Chidori Nagashi*.
3. **Ustalık (Mastery):** Bir jutsuyu kullandıkça o teknikte ustalaşırsınız. Örneğin **Kawarimi** (Yer Değiştirme) tekniğinde ustalık arttıkça ışınlanma mesafesi uzar, bekleme süresi kısalır ve kullanım süresi hızlanır.

---

## Element Etkileşimleri (Kombolar)

Farklı element jutsularını doğru sırayla veya rakibe karşı kullanarak ekstra çarpanlar elde edebilirsiniz:

```mermaid
flowchart LR
    Water["Su Jutsusu<br/>(Islatma)"] -->|"+ Yıldırım Jutsusu"| Shock["1.25× Hasar<br/>+ 2 sn Yavaşlık"]
    Wind["Rüzgar Jutsusu"] -->|"+ Katon: Gokakyu"| Boost["1.20× Hız<br/>+ 1.20× Patlama Alanı"]
    Lightning["Yıldırım Jutsusu"] -->|"× Doton: Doryuheki"| Block["0.50× Hasar Azaltma<br/>(Toprak Yıldırımı Emer)"]
```

---

## Tüm 48 Jutsunun Tam Referansı

Aşağıdaki değerler `docs/JUTSU_BALANCE.md` ve jutsu JSON dosyalarındaki temel (seviye 1) değerlerdir.

### Ateş Tarzı (Katon)

| Resmi Adı | ID | Çakra / Kondisyon | Bekleme | Temel Hasar | Açıklama & Şart |
| --- | --- | --- | --- | ---: | --- |
| **Katon: Gokakyu** | `fireball` | `30` Çakra | `5.0 sn` | `20.0` | Güçlü patlayıcı ateş topu. Rüzgarla güçlenir. |
| **Katon: Hōsenka** | `phoenix_flower` | `26` Çakra | `5.0 sn` | `7.5` | Çoklu ateş mermisi salvosu. |
| **Katon: Haisekisho** | `ash_pile_burning` | `36` Çakra | `9.0 sn` | `20.0` | Alan içi yanıcı kül bulutu ve patlama. |
| **Amaterasu** | `amaterasu` | `150` Çakra + `50` Kond. | `9.0 sn` | `38.0` | **Uchiha.** Sönmeyen siyah alevler (`>100` Çakra gerekir). |

### Yıldırım Tarzı (Raiton)

| Resmi Adı | ID | Çakra / Kondisyon | Bekleme | Temel Hasar | Açıklama & Şart |
| --- | --- | --- | --- | ---: | --- |
| **Chidori** | `chidori` | `35` Çakra | `6.0 sn` | `26.0` | **Parşömen.** Oyundaki en yüksek DPS'li el içi teknik (`4.33 DPS`). |
| **Raiton: Chidori Nagashi** | `chidori_stream` | `65` Çakra | `9.0 sn` | `18.0` | **Parşömen.** Etraftaki tüm hedeflere elektrik akımı yayar. |
| **Kirin** | `kirin` | `130` Çakra | `25.0 sn` | `50.0` | **Parşömen.** Gökyüzünden yıldırım ejderhası indirir (En yüksek tek vuruş). |

### Rüzgar Tarzı (Fūton)

| Resmi Adı | ID | Çakra / Kondisyon | Bekleme | Temel Hasar | Açıklama & Şart |
| --- | --- | --- | --- | ---: | --- |
| **Futon: Toppa** | `wind_breaker` | `20` Çakra | `4.0 sn` | `8.0` | Hızlı, düşük maliyetli rüzgar dalgası. |
| **Futon: Shinkugyoku** | `vacuum_spheres` | `26` Çakra | `5.5 sn` | `6.5` | Seri vakum küreleri fırlatır. |
| **Rasengan** | `rasengan` | `40` Çakra | `8.0 sn` | `22.0` | **Parşömen.** El içi dönen çakra küresi; `R` ile yakın vuruş. |
| **Futon: Rasenshuriken** | `rasenshuriken` | `100` Çakra | `20.0 sn` | `5.5/tick` | **Parşömen.** Fırlatılabilen, çoklu tick hasarı veren yıkıcı teknik. |

### Su (Suiton) ve Toprak (Doton) Tarzı

| Resmi Adı | ID | Çakra / Kondisyon | Bekleme | Temel Hasar | Açıklama & Şart |
| --- | --- | --- | --- | ---: | --- |
| **Suiton: Teppodama** | `water_bullet` | `25` Çakra | `5.0 sn` | `12.0` | Hızlı su mermisi (Yıldırım kombosu için ideal). |
| **Suiton: Suijinheki** | `water_encampment_wall` | `28` Çakra | `8.0 sn` | `10.0` | Çevresel su duvarı savunması ve hasarı. |
| **Suiton: Suiryudan** | `water_dragon` | `75` Çakra | `11.0 sn` | `24.0` | **Parşömen.** Hedefe saldıran dev su ejderhası. |
| **Doton: Doryudan** | `earth_dragon_bullet` | `28` Çakra | `5.5 sn` | `14.0` | Toprak ejderhası mermisi. |
| **Doton: Doryuso** | `stone_spikes` | `70` Çakra | `10.0 sn` | `22.0` | **Parşömen.** Yerden yükselen keskin kaya mızrakları. |
| **Doton: Doryuheki** | `mud_wall` | `25` Çakra | `8.0 sn` | `0.0` | Önünüze koruyucu toprak duvar örer (Yıldırımı `%50` azaltır). |

### Klan ve Kekkei Genkai Teknikleri

| Resmi Adı | ID | Klan / Şart | Çakra / Kond. | Bekleme | Temel Hasar |
| --- | --- | --- | --- | --- | ---: |
| **Sharingan** | `sharingan` | Uchiha (Genin+) | `8` Çakra | `2.0 sn` | `0.0` |
| **Tsukuyomi** | `tsukuyomi` | Uchiha | `80` Çakra | `18.0 sn` | `18.0` |
| **Susanoo** | `susanoo_ribcage` | Uchiha | `60` Çakra | `5.0 sn` | `0.0` |
| **Susanoo: Yoroi** | `armored_susanoo` | Uchiha | `140` Çakra | `25.0 sn` | `24.0` |
| **Rinnegan** | `rinnegan` | Uchiha | `25` Çakra | `0.0 sn` | `0.0` |
| **Shinra Tensei** | `shinra_tensei` | Uchiha / Rinnegan | `160` Çakra | `30.0 sn` | `22.0` |
| **Byakugan** | `byakugan` | Hyūga (Genin+) | `8` Çakra | `2.0 sn` | `0.0` |
| **Hakke Kusho** | `hakke_kusho` | Hyūga | `22` Çakra | `6.0 sn` | `11.0` |
| **Hakke Kaiten** | `hakke_kaiten` | Hyūga | `30` Çakra | `10.0 sn` | `12.0` |
| **Mokuton: Shichuro** | `wood_prison` | Senju | `28` Çakra | `14.0 sn` | `3.5` |
| **Mokuton: Jukai Kotan** | `deep_forest_emergence` | Senju | `85` Çakra | `16.0 sn` | `14.0` |
| **Kagemane** | `shadow_possession` | Nara | `32` Çakra | `12.0 sn` | `2.0` |
| **Kage Kubishibari** | `shadow_strangle` | Nara | `32` Çakra | `12.0 sn` | `10.0` |
| **Kongo Fusa** | `adamantine_chains` | Uzumaki | `70` Çakra | `11.0 sn` | `16.0` |
| **Chakra Ten'i** | `chakra_transfer` | Uzumaki | `35` Çakra | `10.0 sn` | `6.0` |
| **Teshi Sendan** | `digital_shrapnel` | Kaguya | `26` Çakra | `8.0 sn` | `4.5` |
| **Sawarabi no Mai** | `bone_dance` | Kaguya | `60` Çakra | `12.0 sn` | `7.5` |

### Özel, Hareket, Medikal ve Mod Teknikleri

| Resmi Adı | ID | Çakra / Kondisyon | Bekleme | Temel Hasar | Açıklama & Şart |
| --- | --- | --- | --- | ---: | --- |
| **Chakra Kyuin** | `chakra_charge` | `0` | `0.0 sn` | `0.0` | `C` tuşu ile aktif çakra doldurma. |
| **Choyaku** | `leap` | `10` Kondisyon | `0.0 sn` | `0.0` | `X` tuşu ile ninja sıçraması. |
| **Suimen Hoko** | `water_walk` | `2` Çakra | `0.0 sn` | `0.0` | `B` tuşu ile su üstünde yürüme. |
| **Kawarimi** | `kawarimi` | `15` Çakra + `5` Kond. | `5.0 sn` | `0.0` | Arkada kütük bırakarak yer değiştirme kaçışı. |
| **Kage Bunshin** | `shadow_clone` | `30` Çakra | `12.0 sn` | `0.0` | **Parşömen.** Sizinle savaşan gerçekçi gölge klonları çağırır. |
| **Hiraishin** | `hiraishin` | `30` Çakra + `5` Kond. | `2.5 sn` | `0.0` | İşaretli *Hiraishin Kunai* noktasına ışınlanma. |
| **Hiraishin: Ni no Dan** | `hiraishin_level_two` | `70` Çakra + `10` Kond. | `10.0 sn` | `18.0` | Işınlanarak hedefe yüksek hasarlı saldırı. |
| **Chakura no Mesu** | `chakra_scalpel` | `26` Çakra | `9.0 sn` | `9.0` | El içi keskin çakra neşteri. |
| **Iryō: Shōsen** | `mystical_palm` | `18` Çakra | `4.0 sn` | `3.0` | İyileştirici medikal çakra tekniği. |
| **Byakugo no In** | `byakugo_seal` | `65` Çakra | `5.0 sn` | `0.0` | Güçlü iyileşme ve yenilenme mührü. |
| **Sennin Modo** | `sage_mode` | `0` | `10.0 sn` | `0.0` | **Kurbağa Bilge Bossu** yenilerek açılır! |
| **Hachimon Tonko** | `eight_gates` | `15` Kondisyon | `3.0 sn` | `0.0` | **Jōnin+ & Parşömen.** Fiziksel gücü ve hızı katlar. |
| **Hachimon: Shimon** | `eight_gates_death` | `35` Kondisyon | `10.0 sn` | `0.0` | 8. Kapı (Ölüm Kapısı) — muazzam güç, ağır bedel. |
| **Kuchiyose** | `summoning` | `40` Çakra | `20.0 sn` | `6.0` | Sözleşmeli müttefik yaratık çağırır. |

---

## 4 Kuchiyose (Çağırma) Sözleşmesi

**Çağırma Sözleşmesi Parşömeni** (*Summoning Contract Scroll*) kullanarak 4 farklı müttefik türünden biriyle sözleşme imzalayabilirsiniz:

| Tür | Can Çarpanı | Hız Çarpanı | Hasar Çarpanı | Rolü |
| --- | ---: | ---: | ---: | --- |
| **Ninken** (Ninja Köpeği) | `1.00×` | `1.35×` | `1.10×` | Hızlı takip ve çevik saldırı. |
| **Kurbağa** (Toad) | `1.35×` | `0.95×` | `1.25×` | Yüksek can ve ağır ön cephe hasarı. |
| **Yılan** (Snake) | `0.95×` | `1.15×` | `1.20×` | Dengeli hız ve yüksek saldırı gücü. |
| **Sümüklü Böcek** (Slug) | `1.25×` | `0.85×` | `0.55×` | Dayanıklı destek ve iyileştirme odaklı müttefik. |

---

**Önceki Bölüm:** [← 2. Çakra, Stamina ve İlerleme](02-chakra-stamina-ve-ilerleme.md) | **Sonraki Bölüm:** [4. Eşyalar, Silahlar, Zırhlar ve Tarifler →](04-esya-silah-zirh-ve-tarifler.md)

## v1.2 Sistemleri (Özet)
- **Görsel Jutsu Ağacı (`JutsuTab`):** 48 yeteneğin tamamı `Elemental`, `Clan` ve `Core & Special` sekmelerinde önkoşul çizgileri, T1–T5 ustalık göstergeleri ve 8 slotluk hızlı loadout ile gösterilir.
- **Element Kombo Geri Bildirimi & Anti-Farm Ödüller:** 8 element etkileşimi üst-orta `ElementalComboHud` rozeti, partikül ve katmanlı ses vurgusu üretir. Kombo türü başına 80 tick (4s) cooldown uygulanır; düşman isabeti `+5.0` Chakra XP ve `+2` ustalık, çevresel etkileşim `+1.5` Chakra XP kazandırır.
- **4 Çağırma Sözleşmesi Sinerjileri:**
  - `toad`: Toad Slam hedefleri yağla kaplar (sahibin Ateş saldırıları tek seferlik `+%25`, maks. `+8.0F` bonus + 3s yanma).
  - `snake`: Venomous Strike hedeflere 5s boyunca sahibin yakın dövüş saldırılarında `×1.18` açık verir.
  - `slug`: Heal Pulse sahibine `+8.0F` Chakra + 4s `×1.25` pasif chakra yenilenmesi, yakın takım arkadaşlarına `+5.0F` Chakra sağlar.
  - `ninken`: Saldırılar 6s `Glowing` + sahibinden `×1.15` hasar işareti bırakır.
- **El Mührü Ritmi:** Gecikmesiz kademeli `seal_a/b/c` ses ve birinci şahıs chakra nabzı (hareket yetenekleri `0`, dōjutsu/kanal `1`, standart jutsu `2`, Jonin–Kage imza jutsuları `3` vuruş).

## v1.5.0 Rinnegan Deva Yolu Merdiveni (**56/56** Ustalık Ölçeklemesi)

Toplam **56 jutsunun tamamı** **T1–T5 ustalık kademelerinde** ölçeklenir. **Rinnegan** açıldıktan sonra (`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`) paylaşımlı `100t` (5s) kilitle şu sıra açılır:
- **`shinra`:** Yıkımsız itme (`7.5→11.5m`) ve mermi saptırma (`1.25×→1.65×`).
- **`bansho_tenin`:** 10t güdümlü çekim (`22→34m`, `2→4` ikincil hedef).
- **`shinra_tensei`:** `shinra` + `bansho_tenin` (`T3+`) gerektirir.
- **`chibaku_tensei`:** `shinra_tensei` (`T4+`) + `interrupt_chibaku` gerektirir; `78.0` taban hasar, hibrit gerçek-blok meteoru (`6→15m` çap), `chibakuBreakBlocks` sunucu configi (varsayılan `false`).
