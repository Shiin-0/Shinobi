# Shinobi Movement & Shadow Clones

## Chakra Leap (`{{key:key.shinobi.leap}}`)
- **Rank:** Academy Student | **Cost:** 10.0 Stamina | **Cooldown:** None
- Launches you along your look direction from solid ground. Mastery increases leap force and reduces stamina cost.

## Water Walking (`{{key:key.shinobi.water_walk}}`)
- **Players:** Run and fight on water surfaces (`0.12` chakra/tick). Underwater players are pushed up to the surface (`1.0` chakra/tick).
- **Submerge:** Hold **`Shift`** (Sneak) to temporarily sink and swim.
- **NPCs:** Shadow clones, village ninjas, rogue ninjas, Akatsuki ninjas, and bosses also walk and fight on water.

## 360° Wall Walking (Ki Nobori)
- Shares the **same `{{key:key.shinobi.water_walk}}` toggle** as Water Walking.
- Automatically engages when touching a solid wall while not sneaking or swimming (`0.14` chakra/tick).
- **Controls:** Move up, down, left, right, or diagonally using `W`/`A`/`S`/`D` + camera look. Releasing keys clings firmly in place.
- **Ledge Vault:** Pressing forward at the top of a wall vaults cleanly onto the ledge.
- **Detach:** Press **`Shift`**, or look away from the wall and move forward.
- **Wall Jump:** Press **`Space`** while clinging (`6.0` Stamina, `0.5s` cooldown).

## Kage Bunshin (Shadow Clone)
- **Rank:** Chūnin (scroll required) | **Cost:** 30.0 Chakra | **Cooldown:** 12s
- **Mastery Scaling:**
  - **0–99:** 1 clone, 20s lifespan
  - **100–299:** 2 clones, 30s lifespan
  - **300–699:** 4 clones, 45s lifespan (casts basic jutsus you have 250+ mastery in)
  - **700+:** 8 clones, 60s lifespan (faster jutsu cooldowns)
- Clones mirror active Sharingan, Eight Gates, Sage Mode, and Susanoo forms.

### Tactical Commands (3 Active Modes)
**`Shift + Right-click`** any of your clones to cycle modes for all your clones within **64 blocks**:
1. **Follow:** Follows you and engages nearby threats.
2. **Patrol:** Patrols the surrounding area and intercepts enemies.
3. **Hold:** Anchors at the current block position to guard it.

## Double Jump
- **Cost:** `16.0` Stamina (configurable) | **Limit:** 1 extra jump per airborne phase
- Release and press **`Space`** again while in mid-air to perform a short directional boost. Resets when landing or clinging to a wall.
- Disabled during creative flight, Spectator mode, Elytra gliding, swimming, climbing ladders/vines, riding, or while clinging to a wall.
