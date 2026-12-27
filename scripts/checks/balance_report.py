#!/usr/bin/env python3
"""Generate a numerical Jutsu balance report (including Java elements, effective multi-hit/DoT damage, and Java-JSON parity audit)."""

import argparse
import json
import re
import sys
from pathlib import Path

# Default chakra configuration values from ShinobiConfig.java
STARTING_CHAKRA = 100.0
MAX_CHAKRA_CONFIG = 1000.0
TICKS_PER_SECOND = 20.0

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
JUTSU_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "jutsus"
ABILITIES_DIR = REPO_ROOT / "src" / "main" / "java" / "com" / "hamzazengin" / "shinobi" / "abilities"
SHINOBI_ABILITIES_JAVA = ABILITIES_DIR / "ShinobiAbilities.java"

# Verified effective hit/tick multipliers from Java projectile/ability implementations.
# Maps jutsu_id -> (multiplier, short note).
EFFECTIVE_HIT_PROFILES: dict[str, tuple[float, str]] = {
    "phoenix_flower": (4.0, "4 mini fireballs"),
    "vacuum_spheres": (3.0, "3 piercing wind spheres"),
    "bone_dance": (3.0, "3 expanding shockwaves"),
    "digital_shrapnel": (5.0, "5 bone bolts volley"),
    "rasenshuriken": (8.0, "~8 vortex DoT ticks"),
    "wood_prison": (6.0, "~6 root crush ticks"),
    "deep_forest_emergence": (2.0, "wave + pillar impact"),
    "amaterasu": (1.5, "direct + black fire burn"),
    "shadow_strangle": (2.0, "bind + strangle ticks"),
}

# Dual-nature Kekkei Genkai overrides (Ability.matchesNatureAffinity).
DUAL_NATURE_LABELS: dict[str, str] = {
    "wood_prison": "WATER/EARTH",
    "deep_forest_emergence": "WATER/EARTH",
}


def load_java_registry_map() -> dict[str, Path]:
    nab_src = SHINOBI_ABILITIES_JAVA.read_text(encoding="utf-8")
    reg_map = dict(re.findall(r'ABILITY\.register\("([^"]+)",\s*([A-Za-z0-9_]+)::new\)', nab_src))
    java_files = {p.stem: p for p in ABILITIES_DIR.rglob("*.java")}
    return {jid: java_files[cls] for jid, cls in reg_map.items() if cls in java_files}


def _extract_method_return(src: str, method_name: str, default: str) -> str:
    m = re.search(rf"public\s+[^\n]*\b{method_name}\s*\([^)]*\)\s*\{{([^}}]*)\}}", src, re.S)
    if not m:
        return default
    body = m.group(1).strip()
    rm = re.search(r"return\s+([^;]+);", body)
    return rm.group(1).strip() if rm else body


def _parse_float_const(src: str, expr: str) -> float | None:
    cleaned = expr.replace("f", "").replace("F", "").replace("d", "").replace("D", "").strip()
    try:
        return float(eval(cleaned, {"__builtins__": {}}, {}))
    except Exception:
        cm = re.search(rf"static\s+final\s+(?:int|float|double)\s+{re.escape(expr)}\s*=\s*([^;]+);", src)
        if cm:
            return _parse_float_const(src, cm.group(1).strip())
        return None


def inspect_java_defaults(java_path: Path, jutsu_id: str) -> dict:
    src = java_path.read_text(encoding="utf-8")
    raw_elem = _extract_method_return(src, "getChakraElement", "NONE")
    elem = (
        raw_elem.replace("com.hamzazengin.shinobi.abilities.", "")
        .replace("ChakraElement.", "")
        .strip()
    )
    if jutsu_id in DUAL_NATURE_LABELS:
        elem = DUAL_NATURE_LABELS[jutsu_id]

    raw_rank = _extract_method_return(src, "getDefaultRequiredRank", "GENIN")
    rank = (
        raw_rank.replace("com.hamzazengin.shinobi.capabilities.", "")
        .replace("NinjaRank.", "")
        .strip()
    )

    chakra = _parse_float_const(src, _extract_method_return(src, "getDefaultChakraCost", "0.0"))
    stamina = _parse_float_const(src, _extract_method_return(src, "getDefaultStaminaCost", "0.0"))
    cooldown = _parse_float_const(src, _extract_method_return(src, "getDefaultCooldown", "0"))
    damage = _parse_float_const(src, _extract_method_return(src, "getDefaultDamage", "0.0"))

    return {
        "element": elem,
        "requiredRank": rank,
        "chakra_cost": chakra if chakra is not None else 0.0,
        "stamina_cost": stamina if stamina is not None else 0.0,
        "cooldown_ticks": int(round(cooldown)) if cooldown is not None else 0,
        "base_damage": damage if damage is not None else 0.0,
    }


def load_jutsus(jutsu_dir: Path) -> tuple[list[dict], list[str]]:
    """Load all jutsu JSON files and compare against Java defaults."""
    java_map = load_java_registry_map()
    entries: list[dict] = []
    parity_errors: list[str] = []

    for path in sorted(jutsu_dir.glob("*.json"), key=lambda p: p.stem):
        jid = path.stem
        with path.open("r", encoding="utf-8") as f:
            data = json.load(f)

        chakra_cost = float(data.get("chakra_cost", 0.0))
        stamina_cost = float(data.get("stamina_cost", 0.0))
        cooldown_ticks = int(data.get("cooldown_ticks", 0))
        cooldown_sec = cooldown_ticks / TICKS_PER_SECOND
        base_damage = float(data.get("base_damage", 0.0))
        json_rank = data.get("requiredRank")

        java_path = java_map.get(jid)
        if java_path is None:
            parity_errors.append(f"{jid}: missing Java class mapping in ShinobiAbilities.java")
            element = "NONE"
            rank = json_rank or "GENIN"
        else:
            jd = inspect_java_defaults(java_path, jid)
            element = jd["element"]
            rank = json_rank or jd["requiredRank"]
            if json_rank is None:
                parity_errors.append(f"{jid}: JSON missing requiredRank (Java={jd['requiredRank']})")
            elif json_rank != jd["requiredRank"]:
                parity_errors.append(f"{jid}: requiredRank JSON={json_rank} != Java={jd['requiredRank']}")
            if abs(chakra_cost - jd["chakra_cost"]) > 1e-4:
                parity_errors.append(f"{jid}: chakra_cost JSON={chakra_cost} != Java={jd['chakra_cost']}")
            if abs(stamina_cost - jd["stamina_cost"]) > 1e-4:
                parity_errors.append(f"{jid}: stamina_cost JSON={stamina_cost} != Java={jd['stamina_cost']}")
            if cooldown_ticks != jd["cooldown_ticks"]:
                parity_errors.append(f"{jid}: cooldown_ticks JSON={cooldown_ticks} != Java={jd['cooldown_ticks']}")
            if abs(base_damage - jd["base_damage"]) > 1e-4:
                parity_errors.append(f"{jid}: base_damage JSON={base_damage} != Java={jd['base_damage']}")

        mult, hit_note = EFFECTIVE_HIT_PROFILES.get(jid, (1.0, ""))
        effective_damage = base_damage * mult

        if cooldown_ticks > 0 and effective_damage > 0:
            dps_val = effective_damage / cooldown_sec
            dps_str = f"{dps_val:.2f}"
        elif cooldown_ticks == 0 and effective_damage > 0:
            dps_val = None
            dps_str = "burst"
        else:
            dps_val = None
            dps_str = "-"

        if chakra_cost > 0:
            dpc_val = effective_damage / chakra_cost
            dpc_str = f"{dpc_val:.2f}"
            casts_int = int(STARTING_CHAKRA // chakra_cost)
            casts_str = "0 (requires >100 max chakra)" if chakra_cost > STARTING_CHAKRA else str(casts_int)
        else:
            dpc_val = None
            dpc_str = "-"
            casts_int = None
            casts_str = "-"

        entries.append(
            {
                "name": jid,
                "element": element,
                "rank": rank,
                "chakra_cost": chakra_cost,
                "stamina_cost": stamina_cost,
                "cooldown_ticks": cooldown_ticks,
                "cooldown_sec": cooldown_sec,
                "base_damage": base_damage,
                "effective_damage": effective_damage,
                "hit_note": hit_note,
                "dps_val": dps_val,
                "dps_str": dps_str,
                "dpc_val": dpc_val,
                "dpc_str": dpc_str,
                "casts_int": casts_int,
                "casts_str": casts_str,
            }
        )
    return entries, parity_errors


def format_table(rows: list[dict]) -> list[str]:
    lines = [
        "| Jutsu | Element | Rank | Chakra | Stamina | Cooldown | Base Dmg | Eff. Total Dmg | Eff. DPS | Eff. Dmg/CP | Casts @ 100 CP |",
        "| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |",
    ]
    for r in rows:
        cd_str = f"{r['cooldown_ticks']}t ({r['cooldown_sec']:.2f}s)"
        eff_str = (
            f"{r['effective_damage']:.1f} ({r['hit_note']})"
            if r["hit_note"]
            else f"{r['effective_damage']:.1f}"
        )
        lines.append(
            f"| `{r['name']}` | `{r['element']}` | `{r['rank']}` | {r['chakra_cost']:.1f} | "
            f"{r['stamina_cost']:.1f} | {cd_str} | {r['base_damage']:.1f} | {eff_str} | "
            f"{r['dps_str']} | {r['dpc_str']} | {r['casts_str']} |"
        )
    return lines


def generate_report(entries: list[dict], parity_errors: list[str]) -> str:
    damaging = [e for e in entries if e["base_damage"] > 0]
    utility = [e for e in entries if e["base_damage"] == 0]

    damaging.sort(
        key=lambda e: (
            -(e["dps_val"] if e["dps_val"] is not None else -1.0),
            -e["effective_damage"],
            e["name"],
        )
    )
    utility.sort(key=lambda e: e["name"])

    numeric_dps = [e for e in damaging if e["dps_val"] is not None]
    highest_dps = max(numeric_dps, key=lambda e: (e["dps_val"], e["effective_damage"]))
    highest_dmg = max(damaging, key=lambda e: (e["effective_damage"], e["chakra_cost"]))
    highest_chakra = max(entries, key=lambda e: (e["chakra_cost"], e["effective_damage"]))
    over_starting = [e for e in entries if e["chakra_cost"] > STARTING_CHAKRA]

    out: list[str] = []
    out.append("# Jutsu Balance Report")
    out.append("")
    out.append(
        "> **Note:** Elements and parity checks are read directly from Java `Ability` definitions "
        "(`getChakraElement()`, `getDefault*()`), while numeric costs/cooldowns/damage come from "
        "`data/shinobi/jutsus/*.json`. Effective damage includes verified multi-hit, projectile-volley, "
        "and DoT tick profiles from Java implementations."
    )
    out.append("")
    out.append("## Configuration Reference")
    out.append("")
    out.append(f"- **Starting Chakra (`STARTING_CHAKRA`):** `{STARTING_CHAKRA:.1f}` (`ShinobiConfig.java` default)")
    out.append(f"- **Max Chakra Config (`MAX_CHAKRA_CONFIG`):** `{MAX_CHAKRA_CONFIG:.1f}` (`ShinobiConfig.java` default)")
    out.append(f"- **Tick Rate:** `{int(TICKS_PER_SECOND)}` ticks/second")
    out.append("")
    out.append("## Summary Statistics")
    out.append("")
    out.append(f"- **Total Jutsus:** {len(entries)}")
    out.append(f"- **Damaging Jutsus (`base_damage > 0`):** {len(damaging)}")
    out.append(f"- **Utility, Mobility & Mode Jutsus (`base_damage == 0`):** {len(utility)}")
    out.append(
        f"- **Highest Effective DPS:** `{highest_dps['name']}` ({highest_dps['dps_str']} DPS, "
        f"{highest_dps['effective_damage']:.1f} eff. dmg / {highest_dps['cooldown_sec']:.2f}s)"
    )
    out.append(
        f"- **Highest Effective Total Damage:** `{highest_dmg['name']}` ({highest_dmg['effective_damage']:.1f} eff. dmg, "
        f"{highest_dmg['chakra_cost']:.1f} chakra)"
    )
    out.append(
        f"- **Highest Chakra Cost:** `{highest_chakra['name']}` ({highest_chakra['chakra_cost']:.1f} chakra)"
    )
    if over_starting:
        over_list = ", ".join(f"`{e['name']}` ({e['chakra_cost']:.1f} chakra)" for e in over_starting)
        out.append(f"- **Jutsus Exceeding Starting Chakra (`>{STARTING_CHAKRA:.0f}`):** {over_list}")
    else:
        out.append(f"- **Jutsus Exceeding Starting Chakra (`>{STARTING_CHAKRA:.0f}`):** None")
    out.append(f"- **Java ↔ JSON Parity Errors:** {len(parity_errors)}")
    if parity_errors:
        out.append("")
        out.append("### Parity Discrepancies")
        for err in parity_errors:
            out.append(f"- `{err}`")
    out.append("")
    out.append(f"## Damaging Jutsus ({len(damaging)})")
    out.append("")
    out.append("Sorted by Effective DPS (descending).")
    out.append("")
    out.extend(format_table(damaging))
    out.append("")
    out.append(f"## Utility, Mobility & Mode Jutsus ({len(utility)})")
    out.append("")
    out.append("Sorted alphabetically by name.")
    out.append("")
    out.extend(format_table(utility))
    out.append("")
    return "\n".join(out)


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate Shinobi jutsu balance report and check Java-JSON parity.")
    parser.add_argument("--check-parity", action="store_true", help="Exit with code 1 if any Java-JSON drift is found.")
    parser.add_argument("--write", type=Path, help="Optional output markdown file path.")
    args = parser.parse_args()

    entries, parity_errors = load_jutsus(JUTSU_DIR)
    report = generate_report(entries, parity_errors)
    if args.write:
        args.write.write_text(report, encoding="utf-8")
    else:
        print(report, end="")

    if args.check_parity and parity_errors:
        print("\nERROR: Java-JSON parity check failed:", file=sys.stderr)
        for err in parity_errors:
            print(f"  - {err}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
