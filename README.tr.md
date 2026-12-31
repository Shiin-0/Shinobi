![Shinobi](src/main/resources/shinobi_logo.png)

# Shinobi

Çakra/jutsu savaşı, yaşayan köyler, bingo avları, prosedürel ses tasarımı ve otomatik doğrulama hattı sunan NeoForge Minecraft modu.

[English](README.md) · Türkçe

[![Derleme](https://img.shields.io/github/actions/workflow/status/Shiin-0/Shinobi/gradle.yml?branch=main&style=flat-square&color=2f363d&labelColor=1b1f23&label=build)](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml)
[![Sürüm](https://img.shields.io/github/v/release/Shiin-0/Shinobi?style=flat-square&color=2f363d&labelColor=1b1f23&label=release)](https://github.com/Shiin-0/Shinobi/releases)
[![Minecraft / NeoForge](https://img.shields.io/badge/MC%2026.3-NeoForge%2026.3.0.83%2B-2f363d?style=flat-square&labelColor=1b1f23)](https://neoforged.net/)
[![Java 25](https://img.shields.io/badge/Java-25-2f363d?style=flat-square&labelColor=1b1f23)](https://adoptium.net/)
[![Lisans](https://img.shields.io/github/license/Shiin-0/Shinobi?style=flat-square&color=2f363d&labelColor=1b1f23&label=license)](LICENSE)

## Genel Bakış

| Alan | Detay |
| --- | --- |
| Platform | Minecraft `26.3` · NeoForge `26.3.0.83+` · Java `25` |
| İçerik | `56` veri odaklı jutsu · `7` klan · `5` gizli köy · `62` mono OGG ses |
| Yerelleştirme | `8` dil (`tr_tr`, `en_us`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`) · `1353` anahtar |
| Otomatik Testler | `144` JUnit 5 test sınıfı (`694` `@Test`) · `7` GameTest sınıfı (`10` kayıtlı test) |
| Kalite Kapısı | `9` Python doğrulayıcı (`./gradlew checkAllAssets`) · GitHub Actions CI (`gradle.yml`) |

> [!NOTE]
> Oyun içi rehber (**`H`** / `key.shinobi.guide`) `assets/shinobi/guide/` kaynağından 8 dilde sunulur. Kapsamlı 6 bölümlük bağımsız Türkçe oyuncu rehberi [`docs/guide/`](docs/guide/README.md) altında yer alır.

## Mimari

```mermaid
flowchart LR
    A["İstemci Render & HUD<br/>(JutsuVisualEffectRenderer, ShinobiModelLayers)"] --> B["C2S Güvenlik Kapısı<br/>(ServerSecurityValidator)"]
    B --> C["Jutsu & Klan Motoru<br/>(56 Veri Odaklı Yetenek)"]
    C --> D["Bingo Avı Cephesi<br/>(State / Compass / Encounter)"]
    C --> E["Yaşayan Köyler & Savunma<br/>(İtibar / Dalga Üretici)"]
    C --> F["Son Vadi Arenası & Bosslar<br/>(ValleyArenaManager)"]
    D & E & F --> G["Yaşam Döngüsü & CI<br/>(clearAllPlayerCaches, JUnit, GameTest, 9 Kontrol)"]
```

<details>
<summary>Sistem ve Özellik Özeti</summary>

- **Savaş, Jutsu ve Klanlar:** `0–700` ustalık ölçekli `56` veri odaklı jutsu (`data/shinobi/jutsus/`), `7` klan (Uchiha, Hyūga, Uzumaki, Senju, Nara, Kaguya, Gezgin Shinobi), dojutsu ilerlemesi, takımlar, gölge klon komutları ve ölümcül olmayan PvP/Chūnin sınav düelloları.
- **Yaşayan Köyler ve Dünya Üretimi:** Anıtsal Kage binalı `5` biyom uyumlu gizli köy (Konoha, Suna, Kiri, Kumo, Iwa), itibar ve savunma dalgaları, `5` özel yapı ve `11` Japon mimari bloğu.
- **Bingo Avı ve Endgame:** Aktif Bingo sözleşmeleri (`6` S-Rank hedef, `crimson_summoning_seal`), **Son Vadi** arena anıtı, 3 fazlı **Akatsuki Lideri** bossu (`chakra_receiver_rod`, `akatsuki_leader_cloak`) ve Rinnegan Deva Yolu jutsuları (`shinra`, `bansho_tenin`, `chibaku_tensei`).
- **Hareket ve Ekipman:** Çift zıplama, çift basmalı kaçınma, su yürüyüşü (oyuncu ve NPC/klonlar), anti-kick korumalı 360° duvar yürüyüşü, mod değiştiren İkili Tantō, Işık Bombası ve `8` fırlatılabilir eşya için dispenser desteği.
- **Opsiyonel Uyumluluk:** Better Combat, JEI (`26.3`), Curios & Accessories (anti-stacking korumalı soft-bridge) ve Jade / WTHIT.

</details>

<details>
<summary>Kurulum, Yerel Derleme ve Doğrulama</summary>

Minecraft `26.3` için [NeoForge](https://neoforged.net/) kurun, [Releases](https://github.com/Shiin-0/Shinobi/releases) sayfasından `shinobi-1.5.1.jar` dosyasını indirip `.minecraft/mods/` klasörüne ekleyin. Oyun içinde **`H`** tuşuna basarak Shinobi Rehberini açabilirsiniz.

```bash
# Asset, veri JSON, dil, yapı ve denge parite kontrolleri
./gradlew checkAllAssets

# Birim testleri, oyun içi GameTest sunucusu ve paketleme
./gradlew test
./gradlew runGameTestServer
./gradlew assemble

# 8 dil dosyasında çeviri anahtarı ekleme/eşitleme
python3 scripts/tools/sync_lang_keys.py --help
```

</details>

<details>
<summary>Proje Yapısı</summary>

```text
src/main/java/com/hamzazengin/shinobi/
  abilities/     jutsular, yardımcı yetenekler, ustalık ve çakra elementleri
  bingo/         BingoHuntManager cephesi, State, Compass ve Encounter yardımcıları
  client/        modüler renderer'lar, ShinobiModelLayers, HUD, Jutsu Ağacı, rehber
  endgame/       ValleyArenaManager ve sunak ritüel koruması
  events/        PlayerEvents yaşam döngüsü temizliği, savaş ve düellolar
  gametest/      ShinobiModGameTests kayıt noktası + 6 alan GameTest sınıfı
  network/       C2S/S2C paketleri ve ServerSecurityValidator
  village/       itibar, nüfus, VillageDefenseManager
scripts/
  checks/        checkAllAssets tarafından çalıştırılan 9 salt-okunur doğrulayıcı
  generators/    tekrar kullanılabilir prosedürel ses, doku ve yapı üreticileri
  tools/         sync_lang_keys.py
```

</details>

## Dokümantasyon

- [Dokümantasyon Dizini](docs/README.md) · [Oyuncu Rehberi (TR)](docs/guide/README.md) · [Jutsu Dengesi](docs/JUTSU_BALANCE.md)
- [Değişiklik Günlüğü](CHANGELOG.md) · [Script Referansı](scripts/README.md)
- [Katkıda Bulunma](CONTRIBUTING.md) · [Davranış Kuralları](CODE_OF_CONDUCT.md) · [Güvenlik Politikası](SECURITY.md)

## Lisans

[MIT Lisansı](LICENSE) ile lisanslanmıştır — Copyright (c) 2026 Hamza Zengin.

> **Bağımsızlık ve Fikri Mülkiyet Bildirimi:** Naruto, tüm Naruto karakterleri, isimleri, jutsu terminolojisi, klanları ve ilgili fikri mülkiyet hakları Masashi Kishimoto, Shueisha ve Studio Pierrot'ya aittir. Bu hayran yapımı Minecraft modu, orijinal telif hakkı sahipleri, Mojang Studios veya Microsoft ile bağlantılı değildir ve onlar tarafından onaylanmamış veya desteklenmemiştir.
