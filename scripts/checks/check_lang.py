#!/usr/bin/env python3
import json
import re
import sys
from collections import Counter
from pathlib import Path

REQUIRED_LOCALES = [
    "tr_tr",
    "en_us",
    "de_de",
    "es_es",
    "fr_fr",
    "ja_jp",
    "pt_br",
    "ru_ru",
]

PLACEHOLDER_RE = re.compile(r"%(?:\d+\$)?[sdifgeoxX]")
GUIDE_KEY_RE = re.compile(r'Component\.translatable\("([^"]+)"\)')


def load_json_no_bom(path: Path):
    raw = path.read_bytes()
    if raw.startswith(b"\xef\xbb\xbf"):
        raise ValueError("UTF-8 BOM detected")
    return json.loads(raw.decode("utf-8"))


def extract_placeholders(value: str) -> Counter:
    # Ignore literal escaped percent signs %%
    cleaned = value.replace("%%", "")
    return Counter(PLACEHOLDER_RE.findall(cleaned))


def check_guide_files(guide_dir: Path) -> bool:
    has_errors = False
    ref_index_path = guide_dir / "en_us" / "index.json"
    if not ref_index_path.exists():
        print(f"❌ Missing reference guide index: {ref_index_path}", file=sys.stderr)
        return True

    try:
        ref_index = load_json_no_bom(ref_index_path)
    except Exception as e:
        print(f"❌ guide/en_us/index.json: {e}", file=sys.stderr)
        return True

    ref_chapters = ref_index.get("chapters", [])
    ref_ids = [c.get("id") for c in ref_chapters]
    ref_files = [c.get("file") for c in ref_chapters]

    if not ref_chapters:
        print("❌ guide/en_us/index.json has no chapters!", file=sys.stderr)
        return True

    for locale in REQUIRED_LOCALES:
        loc_dir = guide_dir / locale
        idx_path = loc_dir / "index.json"
        if not idx_path.exists():
            print(f"❌ guide/{locale}/index.json missing!", file=sys.stderr)
            has_errors = True
            continue

        try:
            idx = load_json_no_bom(idx_path)
        except Exception as e:
            print(f"❌ guide/{locale}/index.json invalid: {e}", file=sys.stderr)
            has_errors = True
            continue

        chapters = idx.get("chapters", [])
        ids = [c.get("id") for c in chapters]
        files = [c.get("file") for c in chapters]
        if ids != ref_ids or files != ref_files:
            print(f"❌ guide/{locale}/index.json chapters mismatch vs en_us: ids={ids} files={files}", file=sys.stderr)
            has_errors = True
            continue

        for ch in chapters:
            title = ch.get("title", "")
            if not isinstance(title, str) or not title.strip():
                print(f"❌ guide/{locale}/index.json: empty title for chapter {ch.get('id')}", file=sys.stderr)
                has_errors = True
            md_path = loc_dir / ch["file"]
            if not md_path.exists():
                print(f"❌ guide/{locale}/{ch['file']} missing!", file=sys.stderr)
                has_errors = True
                continue
            raw = md_path.read_bytes()
            if raw.startswith(b"\xef\xbb\xbf"):
                print(f"❌ guide/{locale}/{ch['file']}: UTF-8 BOM detected", file=sys.stderr)
                has_errors = True
                continue
            text = raw.decode("utf-8")
            if not text.strip():
                print(f"❌ guide/{locale}/{ch['file']}: file is empty", file=sys.stderr)
                has_errors = True

        referenced = set(files)
        orphans = sorted(p.name for p in loc_dir.glob("*.md") if p.name not in referenced)
        if orphans:
            print(f"❌ guide/{locale}: orphan .md files not listed in index.json: {orphans}", file=sys.stderr)
            has_errors = True

        print(f"✅ guide/{locale}: {len(chapters)} chapters verified")

    return has_errors


def main():
    lang_dir = Path("src/main/resources/assets/shinobi/lang")
    guide_dir = Path("src/main/resources/assets/shinobi/guide")
    guide_screen_path = Path("src/main/java/com/hamzazengin/shinobi/client/gui/ShinobiGuideScreen.java")

    en_path = lang_dir / "en_us.json"
    if not en_path.exists():
        print(f"Error: {en_path} not found!", file=sys.stderr)
        return 1

    try:
        en_data = load_json_no_bom(en_path)
    except Exception as e:
        print(f"❌ en_us.json: {e}", file=sys.stderr)
        return 1

    en_keys = set(en_data.keys())
    has_errors = False

    # Collect translatable keys referenced by ShinobiGuideScreen
    guide_referenced_keys = set()
    if guide_screen_path.exists():
        screen_src = guide_screen_path.read_text(encoding="utf-8")
        guide_referenced_keys = set(GUIDE_KEY_RE.findall(screen_src))
        for k in sorted(guide_referenced_keys):
            if k not in en_keys:
                has_errors = True
                print(f"❌ en_us.json: Missing key referenced in ShinobiGuideScreen: {k}", file=sys.stderr)

    jutsu_suffix_re = re.compile(r"(?i)\b(no\s+jutsu|jutsu|jutsusu)\s*$")
    jutsu_name_keys = sorted(k for k in en_data.keys() if k.startswith("shinobi:"))

    for k in jutsu_name_keys:
        if jutsu_suffix_re.search(en_data[k]):
            has_errors = True
            print(f"❌ en_us.json: Forbidden suffix in jutsu name {k}: {en_data[k]!r}", file=sys.stderr)

    # Check empty values in en_us
    for k, v in en_data.items():
        if not isinstance(v, str) or not v.strip():
            has_errors = True
            print(f"❌ en_us.json: Empty value for key {k}", file=sys.stderr)

    # Ensure all 8 required locales exist
    for locale in REQUIRED_LOCALES:
        p = lang_dir / f"{locale}.json"
        if not p.exists():
            has_errors = True
            print(f"❌ Missing required language file: {p.name}", file=sys.stderr)

    for lang_file in sorted(lang_dir.glob("*.json")):
        if lang_file.name == "en_us.json":
            continue

        try:
            data = load_json_no_bom(lang_file)
        except Exception as e:
            print(f"❌ {lang_file.name}: Invalid JSON / encoding: {e}", file=sys.stderr)
            has_errors = True
            continue

        keys = set(data.keys())
        missing = en_keys - keys
        extra = keys - en_keys
        file_has_err = False

        if missing or extra:
            has_errors = True
            file_has_err = True
            print(f"❌ {lang_file.name}: {len(missing)} missing keys, {len(extra)} extra keys", file=sys.stderr)
            if missing:
                print(f"   Missing sample: {sorted(missing)[:5]}", file=sys.stderr)
            if extra:
                print(f"   Extra sample: {sorted(extra)[:5]}", file=sys.stderr)

        for k in sorted(guide_referenced_keys):
            if k not in data:
                has_errors = True
                file_has_err = True
                print(f"❌ {lang_file.name}: Missing guide UI key {k}", file=sys.stderr)

        for k in sorted(en_keys & keys):
            val = data[k]
            if not isinstance(val, str) or not val.strip():
                has_errors = True
                file_has_err = True
                print(f"❌ {lang_file.name}: Empty value for key {k}", file=sys.stderr)
                continue
            en_ph = extract_placeholders(en_data[k])
            loc_ph = extract_placeholders(val)
            if en_ph != loc_ph:
                has_errors = True
                file_has_err = True
                print(
                    f"❌ {lang_file.name}: Placeholder mismatch in {k}: {dict(loc_ph)} != en_us {dict(en_ph)}",
                    file=sys.stderr,
                )

        if not missing and not extra:
            for k in jutsu_name_keys:
                if data.get(k) != en_data.get(k):
                    has_errors = True
                    file_has_err = True
                    print(
                        f"❌ {lang_file.name}: Jutsu name {k} ({data.get(k)!r}) != en_us.json ({en_data.get(k)!r})",
                        file=sys.stderr,
                    )

        if not file_has_err:
            print(f"✅ {lang_file.name}: Perfect parity ({len(keys)} keys, no empty values, placeholders match)")

    # Verify 8-locale guide Markdown files
    if check_guide_files(guide_dir):
        has_errors = True

    # Verify NeoForge ConfigurationScreen keys for all categories and defines in config/*.java
    config_dir = Path("src/main/java/com/hamzazengin/shinobi/config")
    config_path = config_dir / "ShinobiConfig.java"
    if config_path.exists():
        cfg_src = config_path.read_text(encoding="utf-8")
        consts = dict(re.findall(r'public static final String (\w+)\s*=\s*"([^"]+)";', cfg_src))
        all_cfg_src = "\n".join(p.read_text(encoding="utf-8") for p in sorted(config_dir.glob("*.java")))
        required_cfg_keys = [
            "shinobi.configuration.title",
            "shinobi.configuration.section.shinobi.client.toml",
            "shinobi.configuration.section.shinobi.client.toml.title",
            "shinobi.configuration.section.shinobi.client.toml.tooltip",
            "shinobi.configuration.section.shinobi.server.toml",
            "shinobi.configuration.section.shinobi.server.toml.title",
            "shinobi.configuration.section.shinobi.server.toml.tooltip",
        ]
        for m in re.finditer(r'(?:SERVER_BUILDER|CLIENT_BUILDER|builder)\.push\(([^)]+)\);', all_cfg_src):
            raw_cat = m.group(1).strip()
            if raw_cat.startswith("ShinobiConfig."):
                raw_cat = raw_cat.split(".", 1)[1]
            cat = consts.get(raw_cat, raw_cat.strip('"'))
            for ck in (f"shinobi.configuration.{cat}", f"shinobi.configuration.{cat}.tooltip"):
                if ck not in required_cfg_keys:
                    required_cfg_keys.append(ck)
        for m in re.finditer(r'\.(?:define|defineInRange|defineEnum)\("([^"]+)"', all_cfg_src):
            dk = f"shinobi.configuration.{m.group(1)}"
            if dk not in required_cfg_keys:
                required_cfg_keys.append(dk)
        for m in re.finditer(r'\.translation\("([^"]+)"\)', all_cfg_src):
            tk = m.group(1)
            if tk not in required_cfg_keys:
                required_cfg_keys.append(tk)

        cfg_missing_any = False
        for locale in REQUIRED_LOCALES:
            loc_data = load_json_no_bom(lang_dir / f"{locale}.json")
            missing_cfg = [k for k in required_cfg_keys if k not in loc_data]
            if missing_cfg:
                cfg_missing_any = True
                has_errors = True
                print(f"❌ {locale}.json: Missing {len(missing_cfg)} config keys: {missing_cfg[:8]}", file=sys.stderr)
        if not cfg_missing_any:
            print(f"✅ Config i18n: All {len(required_cfg_keys)} ShinobiConfig keys present in all {len(REQUIRED_LOCALES)} locales")

    if has_errors:
        print("\nLanguage audit failed!", file=sys.stderr)
        return 1
    print(f"\nAll {len(REQUIRED_LOCALES)} language files and guide chapters passed 100%!")
    return 0


if __name__ == "__main__":
    sys.exit(main())
