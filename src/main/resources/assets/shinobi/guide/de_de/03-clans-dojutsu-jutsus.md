# Clans, Dōjutsu und Jutsus

## Fingerzeichen & Wirken
- Es gibt keine manuelle Fingerzeichen-Kombination. Mit `{{key:key.shinobi.jutsu_wheel}}` wählen und mit `{{key:key.shinobi.use_jutsu}}` wirken startet automatisch eine **3-stufige Siegelsequenz**.

## Aktive Clans (7)
| Clan | Bonus / Besonderheit |
| --- | --- |
| Wandernder Shinobi | +20% Meisterschaftsgewinn |
| Uchiha-Clan | Sharingan, Mangekyō (Amaterasu, Tsukuyomi, Susanoo), Rinnegan |
| Hyūga-Clan | Byakugan, Hakke Kusho, Hakke Kaiten |
| Uzumaki-Clan | Adamantine Chains |
| Nara-Clan | Shadow Possession, Shadow Strangle |
| Senju-Clan | Wood Prison, Deep Forest Emergence |
| Kaguya-Clan | Bone Dance, Digital Shrapnel |

## Aktive Dōjutsu (`{{key:key.shinobi.dojutsu}}`)
Nur ein Dōjutsu kann aktiv sein:
- **Sharingan (Uchiha):** 4 Stufen (`0` / `200` / `450` / `700`). Ausweichen 12% → 20% → 28% → 35%, Nachtsicht, Tempo, Stärke und Gegner-Schwächungsaura.
- **Byakugan (Hyūga, Genin+):** 30-Block-Erkennung durch Wände. Sanfte Faust blockiert gegnerische Chakra-Regeneration für **5 Sekunden**.
- **Rinnegan (Uchiha, Kage):** Erfordert Kage, Mangekyō (700+), Gepanzertes Susanoo (350+), 3+ Bosse und 1+ S-Rang-Mission. Elementkosten-Rabatt, Preta-Pfad (35% Schutz, ×3 Chakra) und Shinra Tensei.

## Alle aktiven Fähigkeiten (48)
- **Hilfsfähigkeiten (3):** Chakra-Sprung, Wasser-/Wandlauf, Chakra laden.
- **Basis (5):** Fireball, Kawarimi, Rasengan, Chidori, **Kage Bunshin**.
- **Elemente (11):** **Suiton: Teppodama**, Wind Breaker, Mud Wall, Earth Dragon Bullet, Vacuum Spheres, Stone Spikes, Water Dragon, Phoenix Flower, Chidori Stream, Ash Pile Burning, Water Encampment Wall.
- **Medizinisch (2):** Mystical Palm, Chakra Scalpel.
- **Dōjutsu (3):** Sharingan, Byakugan, Rinnegan.
- **Fortgeschritten / Verboten (15):** Amaterasu, Susanoo Ribcage, Eight Gates, Eight Gates Death, Kirin, Wood Prison, Bone Dance, Shadow Possession, Rasenshuriken, Tsukuyomi, Hakke Kusho, Adamantine Chains, Summoning, Hiraishin, Sage Mode.
- **Clan / ANBU / Kage (9):** Hakke Kaiten, Shadow Strangle, Deep Forest Emergence, Chakra Transfer, Digital Shrapnel, Hiraishin Level Two, Byakugo Seal, Armored Susanoo, Shinra Tensei.

### Überarbeitetes Suiton: Teppodama
- **Kosten:** 25.0 Chakra | **Abklingzeit:** 5s | **Basisschaden:** 12.0
- Großes wachsendes Wasserprojektil mit **3.2-Block-Splash-AoE** (65% Flächenschaden + Rückstoß).
- Löscht normales Feuer im 2-Block-Radius (nicht Amaterasu), **keine Blockzerstörung**.
## Visueller Jutsu-Baum (`JutsuTab`)
- **3 Kategorien:** `Elementar`, `Clan` und `Basis & Spezial` ordnen alle 48 Fähigkeiten mit Voraussetzungslinien und Meisterschaftsstufen (`T1`–`T5`).
- **Schnellausrüstung:** Wähle einen Knoten für Details; klicke auf `#1`–`#8` (oder Rechtsklick auf einen freigeschalteten Knoten) zum Zuweisen/Entfernen.

## Elementarkombos (8) & HUD
- Ausgelöste Synergien zeigen oben mittig ein kompaktes **Elementarkombo-HUD** mit Partikeln und Sound:
  - **Wasser + Blitz:** ×1.25 Schaden + Langsamkeit II
  - **Erde + Blitz:** ×0.85 Erdungsreduktion hinter der Schlammwand
  - **Wind + Feuer:** ×1.35 Geschwindigkeit & Radius
  - **Feuer + Erde:** ×1.35 geschmolzener Schaden
  - **Feuer + Wasser:** Luftkollision → Dampfwolke (Blindheit)
  - **Wind + Wasser:** 5m Rückstoß + Langsamkeit I
  - **Erde + Wasser:** Schlammfalle (Langsamkeit II)
  - **Feuer + Aschewolke:** Asche-Detonation
- **Anti-Farm-Belohnungen:** 4s (80t) Cooldown je Kombotyp. Gegnertreffer gewähren **+5.0 Chakra-EP** & **+2 Meisterschaft**, Umgebungsauslösung nur **+1.5 Chakra-EP**.

## Beschwörungs-Synergien (4)
- **Kröte (`toad`):** Ölbeschichtung (**+25% Feuerschaden**, max. **+8.0**, einmalig + 3s Brand).
- **Schlange (`snake`):** Gift öffnet Ziele (5s **×1.18** Nahkampfschaden des Besitzers).
- **Schnecke (`slug`):** Heilpuls gibt **+8 CP** (**+5 CP** Verbündete) & 4s **×1.25** Chakra-Regeneration.
- **Ninken (`ninken`):** Markiert Beute (6s **Leuchten** + **×1.15** Schaden vom Besitzer).

## v1.5.0 Rinnegan Deva-Pfad (**56/56** Meisterschaft)

Alle **56 Jutsus** skalieren über **T1–T5**. Nach dem **Rinnegan** (`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`), mit `100t` (5s) Sperre: **`shinra`** (`7.5→11.5m`), **`bansho_tenin`** (`22→34m`) → **`shinra_tensei`** → **`chibaku_tensei`** (`78.0` Schaden, `chibakuBreakBlocks = false`).
