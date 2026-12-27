#!/usr/bin/env python3
"""
Generate Minecraft 26.3 recipe-unlock advancements for all recipes in
src/main/resources/data/shinobi/recipe/*.json.
"""

from __future__ import annotations

import json
from pathlib import Path

MOD_ID = "shinobi"
REPO_ROOT = Path(__file__).resolve().parent.parent.parent
RECIPE_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / MOD_ID / "recipe"
ADVANCEMENT_DIR = (
    REPO_ROOT / "src" / "main" / "resources" / "data" / MOD_ID / "advancement" / "recipes"
)

# Priority order for selecting the primary unlock ingredient.
# Mod-specific materials come first (most specific -> general), followed by
# distinctive vanilla materials.
MOD_INGREDIENT_PRIORITY = [
    "shinobi:raw_chakra_metal",
    "shinobi:chakra_metal_block",
    "shinobi:blank_jutsu_scroll",
    "shinobi:jonin_vest",
    "shinobi:chunin_vest",
    "shinobi:tatami",
    "shinobi:explosive_kunai",
    "shinobi:paper_bomb",
    "shinobi:smoke_bomb",
    "shinobi:flash_bomb",
    "shinobi:military_rations_pill",
    "shinobi:medical_pouch",
    "shinobi:senbon",
    "shinobi:shuriken",
    "shinobi:chakra_metal",
    "shinobi:kunai",
]

VANILLA_INGREDIENT_PRIORITY = [
    "minecraft:netherite_ingot",
    "minecraft:netherite_scrap",
    "minecraft:diamond_sword",
    "minecraft:diamond",
    "minecraft:emerald",
    "minecraft:gold_ingot",
    "minecraft:iron_sword",
    "minecraft:iron_block",
    "minecraft:iron_ingot",
    "minecraft:ender_pearl",
    "minecraft:glowstone_dust",
    "minecraft:amethyst_shard",
    "minecraft:lapis_lazuli",
    "minecraft:prismarine_shard",
    "minecraft:compass",
    "minecraft:flower_pot",
    "minecraft:hay_block",
    "minecraft:leather",
    "minecraft:white_terracotta",
    "minecraft:black_wool",
    "minecraft:red_wool",
    "minecraft:gunpowder",
    "minecraft:paper",
    "minecraft:bamboo",
    "minecraft:cooked_porkchop",
    "minecraft:sweet_berries",
    "minecraft:wheat",
    "minecraft:stone_bricks",
    "minecraft:iron_nugget",
]


def extract_ingredients(recipe_data: dict) -> list[str]:
    recipe_type = recipe_data.get("type", "")
    raw_entries: list = []

    if recipe_type == "minecraft:crafting_shaped":
        key_obj = recipe_data.get("key", {})
        # Preserve deterministic key appearance order from pattern if available, else key order
        seen_keys: list[str] = []
        for row in recipe_data.get("pattern", []):
            for ch in row:
                if ch != " " and ch in key_obj and ch not in seen_keys:
                    seen_keys.append(ch)
        for ch in key_obj:
            if ch not in seen_keys:
                seen_keys.append(ch)
        raw_entries = [key_obj[ch] for ch in seen_keys]
    elif recipe_type == "minecraft:crafting_shapeless":
        raw_entries = list(recipe_data.get("ingredients", []))
    elif recipe_type in ("minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking", "minecraft:stonecutting"):
        if "ingredient" in recipe_data:
            raw_entries = [recipe_data["ingredient"]]

    flattened: list[str] = []
    for entry in raw_entries:
        if isinstance(entry, str):
            if entry not in flattened:
                flattened.append(entry)
        elif isinstance(entry, list):
            for child in entry:
                if isinstance(child, str) and child not in flattened:
                    flattened.append(child)
    return flattened


def select_main_ingredient(ingredients: list[str]) -> str:
    if not ingredients:
        raise ValueError("Recipe has no ingredients")

    for candidate in MOD_INGREDIENT_PRIORITY:
        if candidate in ingredients:
            return candidate

    # Any other mod-specific item (non-tag)
    for ing in ingredients:
        if ing.startswith(f"{MOD_ID}:"):
            return ing

    for candidate in VANILLA_INGREDIENT_PRIORITY:
        if candidate in ingredients:
            return candidate

    # Fallback: prefer concrete item IDs over tags if available, else first entry
    for ing in ingredients:
        if not ing.startswith("#"):
            return ing
    return ingredients[0]


def build_advancement(recipe_id: str, main_ingredient: str) -> dict:
    namespaced_recipe = f"{MOD_ID}:{recipe_id}"
    return {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_the_recipe": {
                "conditions": {
                    "recipes": namespaced_recipe,
                },
                "trigger": "minecraft:recipe_unlocked",
            },
            "has_ingredient": {
                "conditions": {
                    "items": [
                        {
                            "items": main_ingredient,
                        }
                    ]
                },
                "trigger": "minecraft:inventory_changed",
            },
        },
        "requirements": [
            [
                "has_the_recipe",
                "has_ingredient",
            ]
        ],
        "rewards": {
            "recipes": [
                namespaced_recipe,
            ]
        },
    }


def main() -> None:
    if not RECIPE_DIR.is_dir():
        raise SystemExit(f"Recipe directory not found: {RECIPE_DIR}")

    ADVANCEMENT_DIR.mkdir(parents=True, exist_ok=True)
    recipe_files = sorted(RECIPE_DIR.glob("*.json"))
    if not recipe_files:
        raise SystemExit(f"No recipe JSON files found in {RECIPE_DIR}")

    generated = 0
    for recipe_path in recipe_files:
        recipe_id = recipe_path.stem
        with recipe_path.open("r", encoding="utf-8") as f:
            recipe_data = json.load(f)

        ingredients = extract_ingredients(recipe_data)
        main_ingredient = select_main_ingredient(ingredients)
        advancement = build_advancement(recipe_id, main_ingredient)

        out_path = ADVANCEMENT_DIR / f"{recipe_id}.json"
        with out_path.open("w", encoding="utf-8") as f:
            json.dump(advancement, f, indent=2)
            f.write("\n")

        generated += 1
        print(f"Generated {recipe_id}.json -> {main_ingredient}")

    print(f"Done. Generated {generated} recipe advancements in {ADVANCEMENT_DIR}")


if __name__ == "__main__":
    main()
