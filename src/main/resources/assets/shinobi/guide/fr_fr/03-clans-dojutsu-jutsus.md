# Clans, Dōjutsu et Jutsus

## Mudrās (Sceaux de Main)
- Aucun combo manuel requis. Choisir avec `{{key:key.shinobi.jutsu_wheel}}` et lancer avec `{{key:key.shinobi.use_jutsu}}` joue automatiquement **3 sceaux**.

## Clans Actifs (7)
| Clan | Bonus / Spécialité |
| --- | --- |
| Shinobi Errant | +20% gain de maîtrise |
| Clan Uchiha | Sharingan, Mangekyō (Amaterasu, Tsukuyomi, Susanoo), Rinnegan |
| Clan Hyūga | Byakugan, Hakke Kusho, Hakke Kaiten |
| Clan Uzumaki | Adamantine Chains |
| Clan Nara | Shadow Possession, Shadow Strangle |
| Clan Senju | Wood Prison, Deep Forest Emergence |
| Clan Kaguya | Bone Dance, Digital Shrapnel |

## Dōjutsu Actifs (`{{key:key.shinobi.dojutsu}}`)
- **Sharingan (Uchiha) :** 4 paliers (`0` / `200` / `450` / `700`). Esquive 12% → 20% → 28% → 35%, vision nocturne, vitesse, force et aura de ralentissement.
- **Byakugan (Hyūga, Genin+) :** Détection 30 blocs à travers les murs. Poing Souple bloque la régénération de chakra **5 secondes**.
- **Rinnegan (Uchiha, Kage) :** Requiert Kage, Mangekyō (700+), Susanoo blindé (350+), 3+ Boss et 1+ mission S. Réduction élémentaire, Voie Preta (35% réduction, ×3 chakra) et Shinra Tensei.

## Toutes les Techniques Actives (48)
- **Utilitaire (3) :** Saut de Chakra, Marche eau/mur, Charge de Chakra.
- **Base (5) :** Fireball, Kawarimi, Rasengan, Chidori, **Kage Bunshin**.
- **Élémentaires (11) :** **Suiton: Teppodama**, Wind Breaker, Mud Wall, Earth Dragon Bullet, Vacuum Spheres, Stone Spikes, Water Dragon, Phoenix Flower, Chidori Stream, Ash Pile Burning, Water Encampment Wall.
- **Médicales (2) :** Mystical Palm, Chakra Scalpel.
- **Dōjutsu (3) :** Sharingan, Byakugan, Rinnegan.
- **Avancées / Interdites (15) :** Amaterasu, Susanoo Ribcage, Eight Gates, Eight Gates Death, Kirin, Wood Prison, Bone Dance, Shadow Possession, Rasenshuriken, Tsukuyomi, Hakke Kusho, Adamantine Chains, Summoning, Hiraishin, Sage Mode.
- **Clan / ANBU / Kage (9) :** Hakke Kaiten, Shadow Strangle, Deep Forest Emergence, Chakra Transfer, Digital Shrapnel, Hiraishin Level Two, Byakugo Seal, Armored Susanoo, Shinra Tensei.

### Suiton: Teppodama Mis à Jour
- **Coût :** 25.0 Chakra | **Recharge :** 5s | **Dégâts de base :** 12.0
- Projectile d'eau grossissant avec **éclaboussure de 3.2 blocs** (65% dégâts de zone + recul).
- Éteint le feu normal sur 2 blocs (hors Amaterasu), **aucune destruction de blocs**.
## Arbre Visuel des Jutsus (`JutsuTab`)
- **3 Catégories :** `Élément`, `Clan` et `Base et Spécial` organisent les 48 techniques avec prérequis et maîtrise (`T1`–`T5`).
- **Équipement Rapide :** Sélectionnez un nœud ; cliquez sur `#1`–`#8` (ou clic droit sur un nœud débloqué) pour assigner ou retirer.

## Combos Élémentaires (8) et HUD
- Chaque synergie affiche un **HUD de Combos Élémentaires** compact en haut au centre :
  - **Eau + Foudre :** ×1.25 dégâts + Lenteur II
  - **Terre + Foudre :** ×0.85 réduction derrière Mur de Boue
  - **Vent + Feu :** ×1.35 vitesse et rayon
  - **Feu + Terre :** ×1.35 dégâts fondus
  - **Feu + Eau :** Collision → Nuage de Vapeur (Cécité)
  - **Vent + Eau :** Recul 5m + Lenteur I
  - **Terre + Eau :** Piège de Boue (Lenteur II)
  - **Feu + Cendre :** Détonation de Cendres
- **Récompenses Anti-Farm :** 4s (80t) de recharge par combo. Cible ennemie : **+5.0 XP Chakra** et **+2 maîtrise** ; environnement : **+1.5 XP Chakra**.

## Synergies d'Invocation (4)
- **Crapaud (`toad`) :** Huile (**+25% dégâts feu**, max **+8.0**, usage unique + 3s brûlure).
- **Serpent (`snake`) :** Venin (5s **×1.18** dégâts mêlée du maître).
- **Limace (`slug`) :** Onde rend **+8 CP** (**+5 CP** alliés) + 4s **×1.25** régén chakra.
- **Ninken (`ninken`) :** Marque la proie (6s **Surbrillance** + **×1.15** dégâts).

## v1.5.0 Voie Deva du Rinnegan (**56/56** Maîtrise)

Les **56 jutsus** évoluent sur **T1–T5**. Après **Rinnegan** (`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`), verrou partagé `100t` (5s) : **`shinra`** (`7.5→11.5m`), **`bansho_tenin`** (`22→34m`) → **`shinra_tensei`** → **`chibaku_tensei`** (`78.0` dégâts, `chibakuBreakBlocks = false`).
