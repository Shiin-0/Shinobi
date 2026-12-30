# Clãs, Dōjutsu e Jutsus

## Selos de Mão
- Não há combo manual. Escolher com `{{key:key.shinobi.jutsu_wheel}}` e usar com `{{key:key.shinobi.use_jutsu}}` executa **3 selos automáticos**.

## Clãs Ativos (7)
| Clã | Bônus / Destaque |
| --- | --- |
| Shinobi Errante | +20% ganho de maestria |
| Clã Uchiha | Sharingan, Mangekyō (Amaterasu, Tsukuyomi, Susanoo), Rinnegan |
| Clã Hyūga | Byakugan, Hakke Kusho, Hakke Kaiten |
| Clã Uzumaki | Adamantine Chains |
| Clã Nara | Shadow Possession, Shadow Strangle |
| Clã Senju | Wood Prison, Deep Forest Emergence |
| Clã Kaguya | Bone Dance, Digital Shrapnel |

## Dōjutsu Ativos (`{{key:key.shinobi.dojutsu}}`)
- **Sharingan (Uchiha):** 4 fases (`0` / `200` / `450` / `700`). Esquiva 12% → 20% → 28% → 35%, visão noturna, velocidade, força e aura debilitante.
- **Byakugan (Hyūga, Genin+):** Detecta inimigos em 30 blocos através de paredes. Punho Gentil trava regeneração de chakra por **5 segundos**.
- **Rinnegan (Uchiha, Kage):** Requer Kage, Mangekyō (700+), Susanoo Blindado (350+), 3+ Chefes e 1+ missão S. Desconto elemental, Caminho Preta (35% redução, ×3 chakra) e Shinra Tensei.

## Todas as Habilidades Ativas (48)
- **Utilidade (3):** Salto de Chakra, Água/Parede, Carregar Chakra.
- **Básicas (5):** Fireball, Kawarimi, Rasengan, Chidori, **Kage Bunshin**.
- **Elementais (11):** **Suiton: Teppodama**, Wind Breaker, Mud Wall, Earth Dragon Bullet, Vacuum Spheres, Stone Spikes, Water Dragon, Phoenix Flower, Chidori Stream, Ash Pile Burning, Water Encampment Wall.
- **Médicas (2):** Mystical Palm, Chakra Scalpel.
- **Dōjutsu (3):** Sharingan, Byakugan, Rinnegan.
- **Avançadas / Proibidas (15):** Amaterasu, Susanoo Ribcage, Eight Gates, Eight Gates Death, Kirin, Wood Prison, Bone Dance, Shadow Possession, Rasenshuriken, Tsukuyomi, Hakke Kusho, Adamantine Chains, Summoning, Hiraishin, Sage Mode.
- **Clã / ANBU / Kage (9):** Hakke Kaiten, Shadow Strangle, Deep Forest Emergence, Chakra Transfer, Digital Shrapnel, Hiraishin Level Two, Byakugo Seal, Armored Susanoo, Shinra Tensei.

### Suiton: Teppodama Atualizado
- **Custo:** 25.0 Chakra | **Recarga:** 5s | **Dano base:** 12.0
- Projétil de água crescente com **respingo de 3.2 blocos** (65% dano em área + repulsão).
- Apaga fogo normal em 2 blocos (não Amaterasu), **sem quebrar blocos**.
## Árvore Visual de Jutsus (`JutsuTab`)
- **3 Categorias:** `Elemental`, `Clã` e `Base e Especial` organizam todas as 48 habilidades com linhas de pré-requisitos e maestria (`T1`–`T5`).
- **Equipamento Rápido:** Selecione um nó; clique em `#1`–`#8` (ou botão direito em um nó desbloqueado) para equipar ou remover.

## Combos Elementais (8) e HUD
- Ao ativar, exibe um **HUD de Combos Elementais** compacto no topo central:
  - **Água + Raio:** ×1.25 dano + Lentidão II
  - **Terra + Raio:** ×0.85 redução atrás do Muro de Lama
  - **Vento + Fogo:** ×1.35 velocidade e raio
  - **Fogo + Terra:** ×1.35 dano derretido
  - **Fogo + Água:** Colisão aérea → Nuvem de Vapor (Cegueira)
  - **Vento + Água:** Empurrão 5m + Lentidão I
  - **Terra + Água:** Armadilha de Lama (Lentidão II)
  - **Fogo + Cinzas:** Detonação de Cinzas
- **Recompensas Anti-Farm:** 4s (80t) de recarga por combo. Acerto em inimigo: **+5.0 XP Chakra** e **+2 maestria**; ambiente: **+1.5 XP Chakra**.

## Sinergias de Invocação (4)
- **Sapo (`toad`):** Óleo (**+25% dano fogo**, máx. **+8.0**, uso único + 3s chamas).
- **Cobra (`snake`):** Veneno (5s **×1.18** dano corpo a corpo do dono).
- **Lesma (`slug`):** Pulso restaura **+8 CP** (**+5 CP** aliados) + 4s **×1.25** regen chakra.
- **Ninken (`ninken`):** Marca presa (6s **Brilho** + **×1.15** dano do dono).

## v1.5.0 Caminho Deva do Rinnegan (**56/56** Maestria)

Todos os **56 jutsus** escalam em **T1–T5**. Após o **Rinnegan** (`KAGE` + `Susanoo: Armored T4+` + `defeat_akatsuki_leader`), com trava de `100t` (5s): **`shinra`** (`7.5→11.5m`), **`bansho_tenin`** (`22→34m`) → **`shinra_tensei`** → **`chibaku_tensei`** (`78.0` dano, `chibakuBreakBlocks = false`).
