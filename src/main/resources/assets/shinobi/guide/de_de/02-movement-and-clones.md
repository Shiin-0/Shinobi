# Shinobi-Bewegung und Schattenklone

## Chakra-Sprung (`{{key:key.shinobi.leap}}`)
- **Rang:** Akademie-Schüler | **Kosten:** 10.0 Ausdauer | **Abklingzeit:** Keine
- Katapultiert dich von festem Boden in Blickrichtung. Meisterschaft erhöht Sprungkraft und senkt Kosten.

## Wasserlauf (`{{key:key.shinobi.water_walk}}`)
- **Spieler:** Laufe und kämpfe auf Wasser (`0.12` Chakra/Tick). Unter Wasser wirst du hochgedrückt (`1.0` Chakra/Tick).
- **Abtauchen:** Halte **`Shift`** (Schleichen), um zu schwimmen oder zu tauchen.
- **NPCs:** Schattenklone, Dorf-Ninjas, abtrünnige Ninjas, Akatsuki und Bosse laufen ebenfalls auf Wasser.

## 360°-Wandlauf (Ki Nobori)
- Nutzt **dieselbe Taste `{{key:key.shinobi.water_walk}}`** wie der Wasserlauf.
- Aktiviert sich automatisch an festen Wänden (`0.14` Chakra/Tick).
- **Steuerung:** Mit `W`/`A`/`S`/`D` + Blickrichtung in alle Richtungen laufen; Loslassen hält dich fest.
- **Kante:** Oben nach vorn drücken klettert automatisch hinauf.
- **Lösen:** **`Shift`** drücken oder wegblicken und vorwärts gehen.
- **Wandsprung:** **`Leertaste`** an der Wand (`6.0` Ausdauer, `0.5s` Abklingzeit).

## Kage Bunshin (Schattenklon)
- **Rang:** Chūnin (Schriftrolle nötig) | **Kosten:** 30.0 Chakra | **Abklingzeit:** 12s
- **Meisterschaft:**
  - **0–99:** 1 Klon, 20s
  - **100–299:** 2 Klone, 30s
  - **300–699:** 4 Klone, 45s (wirkt Grund-Jutsus ab 250 Meisterschaft)
  - **700+:** 8 Klone, 60s (schnellere Abklingzeiten)
- Klone spiegeln aktive Sharingan-, Acht-Tore-, Eremitenmodus- und Susanoo-Formen.

### Taktische Befehle (3 aktive Modi)
**`Shift + Rechtsklick`** auf einen eigenen Klon schaltet alle Klone im Umkreis von **64 Blöcken** um:
1. **Folgen:** Folgt dir und greift Gegner an.
2. **Patrouille:** Bewacht die Umgebung aktiv.
3. **Position halten:** Bleibt an der aktuellen Blockposition stehen.

## Doppelsprung (Double Jump)
- **Kosten:** `16.0` Ausdauer (konfigurierbar) | **Limit:** 1 zusätzlicher Sprung in der Luft
- Lasse **`Space`** in der Luft los und drücke erneut für einen kurzen Richtungsschub. Wird beim Landen oder Wandkontakt zurückgesetzt.
- Deaktiviert bei Kreativflug, Zuschauer-Modus, Elytra-Gleitflug, Schwimmen, Klettern, Reiten oder aktivem Wandlauf.
