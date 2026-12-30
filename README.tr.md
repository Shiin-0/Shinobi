![Shinobi](src/main/resources/shinobi_logo.png)

# Shinobi

[![Build](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml/badge.svg)](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml) [![License: MIT](https://img.shields.io/github/license/Shiin-0/Shinobi)](LICENSE) [![Release](https://img.shields.io/github/v/release/Shiin-0/Shinobi?include_prereleases)](https://github.com/Shiin-0/Shinobi/releases) ![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-62b47a) ![NeoForge](https://img.shields.io/badge/NeoForge-26.3.0.83%2B-orange) ![Java 25](https://img.shields.io/badge/Java-25-blue)

[English README](README.md) | [Değişiklik Günlüğü](CHANGELOG.md) | [Dokümanlar](docs/README.md) | [Jutsu Dengesi](docs/JUTSU_BALANCE.md)

**Shinobi**, Minecraft **26.3 NeoForge** için sıfırdan temiz oda (clean-room) olarak geliştirilmiş; veri odaklı jutsular, ninja klanları ve dojutsu, 3B shinobi silahları, anıtsal Kage binalarına sahip yenilenen gizli köyler, geleneksel Japon yapı blokları, özgün mono 3B ses tasarımı ve 8 dilde oyun içi rehber sunan bağımsız bir moddur.

## Özellikler

### Savaş, Jutsu ve İlerleme
- **56 veri odaklı jutsu** (`data/shinobi/jutsus/`): el mührü kombinasyonları, çakra/dayanıklılık bedelleri, element yatkınlıkları, **`0–700` ustalık kademeleri** ve **56/56** Java ↔ JSON paritesi + T1–T5 ustalık ölçeklemesi.
- **v1.5.0 Endgame Zirvesi:** Aktif Bingo Avı (`BingoBookItem`, 6 S-Rank hedef, `crimson_summoning_seal`), End Portalı nadirliğinde **Son Vadi (`valley_of_the_end`)** anıtı (`concentric_rings 32/3/128`), 3 fazlı **Akatsuki Lideri** bossu (tek parça `.obj` `chakra_receiver_rod`, `akatsuki_leader_cloak`, 5 köy `+100` itibar), Rinnegan Deva Yolu teknikleri (`shinra`, `bansho_tenin`, `chibaku_tensei` hibrit gerçek-blok meteoru) ve 5 yeni başarım.
- **v1.4.0 Klan Son-Oyun Eşitliği:** Özel 3B modeller ve özgün mono seslerle 5 yeni Uchiha dışı Kage jutsusu (`eight_trigrams_64_palms`, `shadow_sewing`, `wood_golem`, `four_violet_flames`, `bracken_dance`), PvP ölçek korumalı 5 kademeli zirve dengeleme ve Görsel Jutsu Ağacı'nda serbest 2D pan/zoom.
- **7 ninja klanı** (Uchiha, **Hyūga** Gentle Fist pasifi ve çakra çekme, Uzumaki, Senju, **Nara** kondisyon/bekleme süresi pasifleri, Kaguya, Gezgin Shinobi), dojutsu ilerlemesi, rütbe sistemi ve 5 köyün tamamında görev panoları.
- **Gölge klonu taktik komutları**, oyuncu başına küresel klon sınırı, senkronize klon komboları, rütbeye göre ölçeklenen pusular, kalıcı çok oyunculu **Takım (Squad)** sistemi ve ortak görevler, ölümcül olmayan 1v1 **PvP ve Chūnin Sınavı düelloları** (`/shinobi duel`).

### Hareket ve Yapılandırma
- Çakra sıçrayışı, kondisyon tabanlı havada **Çift Zıplama (Double Jump)** ve çift basmalı kaçınma (dodge, ayarlanabilir 160 ms pencere).
- Hem oyuncu hem de shinobi NPC/klonlar için su yürüyüşü; sunucu-otoriter anti-kick korumalı 360° duvar yürüyüşü ve duvardan sıçrama/aşma.
- Senkronize sunucu yapılandırması (`shinobi-synced.toml` / `ModConfig.Type.SYNCED`) ve 8 dilde tam yerelleştirilmiş oyun içi Config ekranı (`Mods → Shinobi → Config`).

### Silahlar ve Taktik Ekipman
- **Çakra Metali** (3B külçe modeli), tek eşyayla mod değiştiren **İkili Tantō**, Kunai, Shuriken, Fūma Shuriken, Hiraishin Kunai, Patlayıcı Kunai, Patlayıcı Kağıt, Senbon, Samehada, Kusanagi, Kubikiribōchō, Gunbai Uchiwa ve ANBU Tantō.
- Geçici ışık ve 2 saniyelik geçici körlük efektli **Işık Bombası (Flash Bomb / Hikaridama)**.
- 8 fırlatılabilir ninja eşyası için Dispenser desteği, 5 köy kafa bandı, 5 Kage şapkası, ANBU maskeleri ve taktik zırhlar.

### Opsiyonel Mod Uyumluluğu
- **Better Combat** (yakın dövüş `weapon_attributes`), **JEI** (`26.3`, 8 dilde bilgi sayfaları ve dahili eşya gizleme), **Curios** ve **Accessories** (veri etiketleri + kategori bazlı anti-stacking korumalı sıfır-bağımlılıklı soft-bridge) ve **Jade** / **WTHIT** (otomatik gizlenen hedef HUD).

### Dünya Üretimi ve Mimari
- **Yenilenen 5 gizli köy** (Konoha, Suna, Kiri, Kumo, Iwa): biyoma uygun yerleşim, birleşik yol/kapı topolojisi ve anıtsal Kage binaları.
- **5 özel yapı (landmarks)**, boss karşılaşmaları (Uchiha Koruyucusu, Kurbağa Bilge, Akatsuki, Chūnin Şampiyonu) ve kaçak shinobiler.
- **11 Japon/shinobi yapı ve dekorasyon bloğu**: `kawara_tiles`, `kawara_stairs`, `kawara_slab`, `shikkui_plaster`, `shikkui_timber_wall` (X/Y/Z eksenli), `shoji_door`, `paper_lantern` (tavan/duvar/zemin, waterloggable, ışık 14), `chabudai_table`, `zabuton_cushion` (oturulabilir), `scroll_shelf` ve `noren_curtain` (içinden geçilebilir).

### Ses, Yerelleştirme ve Oyun İçi Rehber
- **62 özgün mono 44.1 kHz OGG Vorbis** ses efekti (`57` `SoundEvent`, `scripts/generators/sound_dsp.py`): el mühürleri, Chidori, Rasengan, Sharingan, Shinra Tensei, Suiton Su Mermisi, İkili Tantō çekme/kılıflama, Işık Bombası ve boss sesleri; `sounds.json` varyasyonları ve 8 dilde altyazılar.
- **8 dilde tam yerelleştirme** (**1353 anahtar** birebir eşitlik): `tr_tr`, `en_us`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`.
- **Oyun içi rehber** (8 dilde 7 doğrulanmış bölüm, tek kaynak: `assets/shinobi/guide/`): otomatik dil algılama, dil değiştirme butonu ve canlı `{{key:...}}` tuş ataması gösterimi. Erişim için **`H`** (`key.shinobi.guide`) tuşuna basın veya Ninja Menüsündeki rehber butonunu kullanın.

## Gereksinimler ve Kurulum

- **Minecraft:** `26.3` (`[26.3,26.4)`)
- **Mod Yükleyici:** NeoForge `26.3.0.83+` (`[26.3.0,26.4)`)
- **Java:** Java `25`
- **Bağımlılık:** Yok (bağımsız — yalnızca NeoForge ve Minecraft gerekir).

1. Minecraft `26.3` için [NeoForge](https://neoforged.net/) kurun.
2. [Releases](https://github.com/Shiin-0/Shinobi/releases) sayfasından `shinobi-1.5.0.jar` dosyasını indirin.
3. JAR dosyasını `.minecraft/mods/` klasörüne koyun ve oyunu başlatın.
4. Oyun içinde **`H`** tuşuna basarak Shinobi Rehberini açabilirsiniz.

## Kaynaktan Derleme ve Doğrulama

```bash
./gradlew clean build
```

Oynanabilir JAR dosyası `build/libs/shinobi-<sürüm>.jar` altında üretilir.

Doğrulama scriptleri (`./gradlew checkAllAssets` ile de çalışır):

```bash
python3 scripts/checks/balance_report.py --check-parity
python3 scripts/checks/check_structures.py
python3 scripts/checks/check_structure_lanterns.py
python3 scripts/checks/check_sounds.py
python3 scripts/checks/check_lang.py
python3 scripts/checks/check_data_json.py
python3 scripts/checks/check_item_models.py
python3 scripts/checks/check_model_parts.py
python3 scripts/checks/check_unused_textures.py
```

## Mimari ve Geliştirme Araçları

- **Sunucu tarafı C2S doğrulama:** `ServerSecurityValidator`, paket işleyicileri sunucu durumunu değiştirmeden önce tick tabanlı hız sınırlaması (`20` paket / `20` tick), canlı/izleyici olmayan oyuncu kontrolleri ve yetenek kilidi/çakra/bekleme süresi/ilerleme doğrulaması uygular.
- **Modüler config ve uyumluluk:** Yapılandırma `ShinobiConfig`, `ClientConfigSection`, `ServerPlayerConfigSection`, `ServerCombatWorldConfigSection` ve `ServerSocialConfigSection` sınıflarına ayrılmıştır. Opsiyonel mod entegrasyonları `compat/` altındadır (`ShinobiCompat`, `ShinobiEquipmentBridge`, `CuriosSlotBridge`, `AccessoriesSlotBridge`, `ShinobiJeiPlugin`).
- **Veri üretimi ve oyun içi rehber:** `datagen/` sağlayıcıları (`ShinobiDataGenerators`, `ShinobiBlockStateProvider`, `ShinobiItemModelProvider`, `ShinobiGlobalLootModifierProvider`, `RecipeGen`) kaynakları üretir; `GuideRepository`, `assets/shinobi/guide/` altındaki Markdown bölümlerini yükler ve önbelleğe alır.
- **Prosedürel ses araçları:** `scripts/generators/sound_dsp.py` mono 44.1 kHz OGG Vorbis ses efektlerini sentezler; `scripts/checks/check_sounds.py` ise `sounds.json` eşleşmesi ve altyazı tutarlılığını doğrular.
- **Otomatik kalite hattı:** `scripts/checks/` altındaki 9 Python doğrulama scripti (`./gradlew checkAllAssets`), birim testleri (`./gradlew test`) ve oyun içi `ShinobiModGameTests` GitHub Actions CI üzerinde çalıştırılır.

## Katkıda Bulunma

[CONTRIBUTING.md](CONTRIBUTING.md), [Davranış Kuralları](CODE_OF_CONDUCT.md) ve [Güvenlik Politikası](SECURITY.md) dosyalarına bakın. Hata ve önerileri [Issues](https://github.com/Shiin-0/Shinobi/issues/new/choose) üzerinden bildirebilirsiniz.

## Lisans

[MIT Lisansı](LICENSE) ile lisanslanmıştır — Copyright (c) 2026 Hamza Zengin.

> **Bağımsızlık ve Fikri Mülkiyet Bildirimi:** Naruto, tüm Naruto karakterleri, isimleri, jutsu terminolojisi, klanları ve ilgili fikri mülkiyet hakları Masashi Kishimoto, Shueisha ve Studio Pierrot'ya aittir. Bu hayran yapımı Minecraft modu, orijinal telif hakkı sahipleri, Mojang Studios veya Microsoft ile bağlantılı değildir ve onlar tarafından onaylanmamış veya desteklenmemiştir.
