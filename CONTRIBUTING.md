# Contributing to Shinobi

Thanks for helping! / Katkılarınız için teşekkürler.

## Setup
- Java 25, Minecraft 26.3, NeoForge 26.3.0.83+
- `./gradlew runClient` to play, `./gradlew clean build test runGameTestServer` to verify.

## Guidelines
- Jutsus are data-driven: edit `data/shinobi/jutsus/` and update `docs/JUTSU_BALANCE.md`.
- Add translation keys to every language file via `python3 scripts/tools/sync_lang_keys.py`; `./gradlew checkAllAssets` validates them.
- Use [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `assets:`, `docs:`).
- Open a PR against `main`; fill in the template.
- Assets must be original or properly licensed (clean-room project).
