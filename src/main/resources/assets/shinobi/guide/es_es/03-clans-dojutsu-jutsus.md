# Clanes, Dōjutsu y Jutsus

## Sellos de Mano
- No hay combinación manual. Elegir jutsu con `{{key:key.shinobi.jutsu_wheel}}` y lanzarlo con `{{key:key.shinobi.use_jutsu}}` reproduce una **secuencia automática de 3 sellos**.

## Clanes Activos (7)
| Clan | Ventaja / Técnica |
| --- | --- |
| Shinobi Errante | +20% ganancia de maestría |
| Clan Uchiha | Sharingan, Mangekyō (Amaterasu, Tsukuyomi, Susanoo), Rinnegan |
| Clan Hyūga | Byakugan, Hakke Kusho, Hakke Kaiten |
| Clan Uzumaki | Adamantine Chains |
| Clan Nara | Shadow Possession, Shadow Strangle |
| Clan Senju | Wood Prison, Deep Forest Emergence |
| Clan Kaguya | Bone Dance, Digital Shrapnel |

## Dōjutsu Activos (`{{key:key.shinobi.dojutsu}}`)
- **Sharingan (Uchiha):** 4 fases (`0` / `200` / `450` / `700`). Esquiva 12% → 20% → 28% → 35%, visión nocturna, velocidad, fuerza y aura debilitadora.
- **Byakugan (Hyūga, Genin+):** Detecta enemigos a 30 bloques a través de paredes. Puño Suave bloquea regeneración de chakra **5 segundos**.
- **Rinnegan (Uchiha, Kage):** Requiere Kage, Mangekyō (700+), Susanoo blindado (350+), 3+ Jefes y 1+ misión S. Descuento elemental, Camino Preta (35% reducción, ×3 chakra) y Shinra Tensei.

## Todas las Habilidades Activas (48)
- **Utilidad (3):** Salto de Chakra, Agua/Pared, Cargar Chakra.
- **Básicas (5):** Fireball, Kawarimi, Rasengan, Chidori, **Kage Bunshin**.
- **Elementales (11):** **Suiton: Teppodama**, Wind Breaker, Mud Wall, Earth Dragon Bullet, Vacuum Spheres, Stone Spikes, Water Dragon, Phoenix Flower, Chidori Stream, Ash Pile Burning, Water Encampment Wall.
- **Médicas (2):** Mystical Palm, Chakra Scalpel.
- **Dōjutsu (3):** Sharingan, Byakugan, Rinnegan.
- **Avanzadas / Prohibidas (15):** Amaterasu, Susanoo Ribcage, Eight Gates, Eight Gates Death, Kirin, Wood Prison, Bone Dance, Shadow Possession, Rasenshuriken, Tsukuyomi, Hakke Kusho, Adamantine Chains, Summoning, Hiraishin, Sage Mode.
- **Clan / ANBU / Kage (9):** Hakke Kaiten, Shadow Strangle, Deep Forest Emergence, Chakra Transfer, Digital Shrapnel, Hiraishin Level Two, Byakugo Seal, Armored Susanoo, Shinra Tensei.

### Suiton: Teppodama Actualizado
- **Coste:** 25.0 Chakra | **Espera:** 5s | **Daño base:** 12.0
- Proyectil de agua creciente con **salpicadura de 3.2 bloques** (65% daño de área + empuje).
- Apaga fuego normal en 2 bloques (no Amaterasu), **sin romper bloques**.
## Árbol Visual de Jutsus (`JutsuTab`)
- **3 Categorías:** `Elemental`, `Clan` y `Base y Especial` organizan las 48 habilidades con líneas de requisitos y maestría (`T1`–`T5`).
- **Equipamiento Rápido:** Selecciona un nodo para ver detalles; haz clic en `#1`–`#8` (o clic derecho en un nodo desbloqueado) para asignar o quitar.

## Combos Elementales (8) y HUD
- Al activarse, aparece un **HUD de Combos Elementales** compacto arriba al centro:
  - **Agua + Rayo:** ×1.25 daño + Lentitud II
  - **Tierra + Rayo:** ×0.85 reducción tras Muro de Barro
  - **Viento + Fuego:** ×1.35 velocidad y radio
  - **Fuego + Tierra:** ×1.35 daño fundido
  - **Fuego + Agua:** Choque aéreo → Nube de Vapor (Ceguera)
  - **Viento + Agua:** Empuje 5m + Lentitud I
  - **Tierra + Agua:** Trampa de Lodo (Lentitud II)
  - **Fuego + Ceniza:** Detonación de Cenizas
- **Recompensas Anti-Farm:** 4s (80t) de enfriamiento por combo. Golpe a enemigos: **+5.0 XP Chakra** y **+2 maestría**; entorno: **+1.5 XP Chakra**.

## Sinergias de Invocación (4)
- **Sapo (`toad`):** Aceite (**+25% daño de fuego**, máx. **+8.0**, un uso + 3s llamas).
- **Serpiente (`snake`):** Veneno (5s **×1.18** daño cuerpo a cuerpo del dueño).
- **Babosa (`slug`):** Pulso cura y da **+8 CP** (**+5 CP** aliados) + 4s **×1.25** regen de chakra.
- **Ninken (`ninken`):** Marca presa (6s **Brillo** + **×1.15** daño del dueño).

## v1.5.0 Camino Deva del Rinnegan (**56/56** Maestría)

Los **56 jutsus** escalan en **T1–T5**. Tras desbloquear **Rinnegan** (`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`), con bloqueo de `100t` (5s): **`shinra`** (`7.5→11.5m`), **`bansho_tenin`** (`22→34m`) → **`shinra_tensei`** → **`chibaku_tensei`** (`78.0` daño, `chibakuBreakBlocks = false`).
