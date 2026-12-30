package com.hamzazengin.shinobi.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Defines and caches the {@code server.ambush}, {@code server.ai}, {@code server.clones},
 * {@code server.jutsu}, and {@code server.weapons} configuration sections.
 */
final class ServerCombatWorldConfigSection {

    final ModConfigSpec.BooleanValue ambushEnabled;
    final ModConfigSpec.IntValue ambushCheckIntervalTicks;
    final ModConfigSpec.IntValue ambushPlayerCooldownTicks;
    final ModConfigSpec.DoubleValue ambushChanceMultiplier;

    final ModConfigSpec.BooleanValue aiLeadAimEnabled;
    final ModConfigSpec.DoubleValue aiLeadFactorBasicMob;
    final ModConfigSpec.DoubleValue aiLeadFactorClone;
    final ModConfigSpec.DoubleValue aiLeadFactorEliteBoss;
    final ModConfigSpec.BooleanValue aiWindupStrafeEnabled;
    final ModConfigSpec.DoubleValue aiWindupStrafeSpeed;
    final ModConfigSpec.BooleanValue aiAllyLineOfFireCheck;
    final ModConfigSpec.DoubleValue aiAllyLineOfFireRange;

    final ModConfigSpec.IntValue maxActiveClonesPerPlayer;
    final ModConfigSpec.IntValue maxGlobalActiveClones;
    final ModConfigSpec.DoubleValue cloneFormationRadius;
    final ModConfigSpec.DoubleValue cloneHoldMaxDistance;
    final ModConfigSpec.DoubleValue clonePatrolMinRadius;
    final ModConfigSpec.DoubleValue clonePatrolMaxRadius;
    final ModConfigSpec.BooleanValue cloneSyncComboEnabled;
    final ModConfigSpec.DoubleValue cloneSyncComboRadius;
    final ModConfigSpec.IntValue cloneSyncComboMaxClones;
    final ModConfigSpec.DoubleValue cloneSyncComboDamageMult;
    final ModConfigSpec.IntValue cloneSyncComboCooldownTicks;

    final ModConfigSpec.BooleanValue jutsuWorldDamage;
    final ModConfigSpec.DoubleValue jutsuDamageMultiplier;
    final ModConfigSpec.BooleanValue amaterasuPlaceFire;
    final ModConfigSpec.BooleanValue chibakuBreakBlocks;
    final ModConfigSpec.IntValue amaterasuDurationTicks;

    final ModConfigSpec.DoubleValue kawarimiMinDistance;
    final ModConfigSpec.DoubleValue kawarimiMaxDistance;
    final ModConfigSpec.IntValue kawarimiMinCooldownTicks;
    final ModConfigSpec.IntValue kawarimiMaxCooldownTicks;
    final ModConfigSpec.IntValue kawarimiMinCastTicks;
    final ModConfigSpec.IntValue kawarimiMaxCastTicks;

    final ModConfigSpec.DoubleValue waterLightningDamageMult;
    final ModConfigSpec.IntValue waterLightningSlownessTicks;
    final ModConfigSpec.DoubleValue earthLightningDamageMult;
    final ModConfigSpec.DoubleValue windFireSpeedMult;
    final ModConfigSpec.DoubleValue windFireRadiusMult;

    final ModConfigSpec.BooleanValue paperbombBlockDamage;
    final ModConfigSpec.DoubleValue paperbombExplosionRadius;
    final ModConfigSpec.BooleanValue kunaiBlockDamage;
    final ModConfigSpec.DoubleValue kunaiExplosionRadius;

    ServerCombatWorldConfigSection(ModConfigSpec.Builder builder) {
        builder.push(ShinobiConfig.CATEGORY_AMBUSH);
        ambushEnabled = builder.comment("Enable rank-scaled dynamic night/open-field ninja ambushes")
                .define("ambushEnabled", true);
        ambushCheckIntervalTicks = builder.comment("Interval in ticks between ambush checks (6000 = 5 min)")
                .defineInRange("ambushCheckIntervalTicks", 6000, 1200, 72000);
        ambushPlayerCooldownTicks = builder.comment("Minimum ticks between ambushes per player (36000 = 30 min)")
                .defineInRange("ambushPlayerCooldownTicks", 36000, 6000, 144000);
        ambushChanceMultiplier = builder.comment("Multiplier applied to rank-based ambush trigger chances")
                .defineInRange("ambushChanceMultiplier", 1.0D, 0.0D, 3.0D);
        builder.pop();

        builder.push(ShinobiConfig.CATEGORY_AI);
        aiLeadAimEnabled = builder.comment("Enable predictive lead aiming for ninja mobs and clones")
                .define("aiLeadAimEnabled", true);
        aiLeadFactorBasicMob = builder.comment("Predictive aim factor for Rogue/Village ninja mobs")
                .defineInRange("aiLeadFactorBasicMob", 0.35D, 0.0D, 1.0D);
        aiLeadFactorClone = builder.comment("Predictive aim factor for Shadow Clones")
                .defineInRange("aiLeadFactorClone", 0.45D, 0.0D, 1.0D);
        aiLeadFactorEliteBoss = builder.comment("Predictive aim factor for Akatsuki/Boss entities")
                .defineInRange("aiLeadFactorEliteBoss", 0.65D, 0.0D, 1.0D);
        aiWindupStrafeEnabled = builder.comment("Enable tactical side-strafing during hand-seal windup")
                .define("aiWindupStrafeEnabled", true);
        aiWindupStrafeSpeed = builder.comment("Side-strafe speed factor during hand-seal windup")
                .defineInRange("aiWindupStrafeSpeed", 0.45D, 0.0D, 1.0D);
        aiAllyLineOfFireCheck = builder.comment("Prevent mobs/clones from firing projectiles through allies")
                .define("aiAllyLineOfFireCheck", true);
        aiAllyLineOfFireRange = builder.comment("Forward check distance in blocks for ally line-of-fire")
                .defineInRange("aiAllyLineOfFireRange", 3.5D, 1.0D, 8.0D);
        builder.pop();

        builder.push(ShinobiConfig.CATEGORY_CLONES);
        maxActiveClonesPerPlayer = builder.comment("Maximum number of simultaneous active Shadow Clones allowed per player (FIFO eviction on overflow)")
                .translation("shinobi.configuration.maxActiveClonesPerPlayer")
                .defineInRange("maxActiveClonesPerPlayer", 8, 1, 32);
        maxGlobalActiveClones = builder.comment("Maximum number of simultaneous active non-decoy Shadow Clones allowed server-wide (global FIFO eviction on overflow)")
                .translation("shinobi.configuration.maxGlobalActiveClones")
                .defineInRange("maxGlobalActiveClones", 64, 8, 512);
        cloneFormationRadius = builder.comment("Angular formation radius around owner/target to prevent clumping")
                .defineInRange("cloneFormationRadius", 2.8D, 1.0D, 8.0D);
        cloneHoldMaxDistance = builder.comment("Max distance clones chase away from hold anchor in MODE_HOLD")
                .defineInRange("cloneHoldMaxDistance", 8.0D, 2.0D, 32.0D);
        clonePatrolMinRadius = builder.comment("Minimum patrol radius around owner in MODE_PATROL")
                .defineInRange("clonePatrolMinRadius", 5.0D, 2.0D, 16.0D);
        clonePatrolMaxRadius = builder.comment("Maximum patrol radius around owner in MODE_PATROL")
                .defineInRange("clonePatrolMaxRadius", 12.0D, 4.0D, 32.0D);
        cloneSyncComboEnabled = builder.comment("Enable synchronized clone support attacks on owner jutsu cast")
                .define("cloneSyncComboEnabled", true);
        cloneSyncComboRadius = builder.comment("Search radius in blocks for synchronized clone combos")
                .defineInRange("cloneSyncComboRadius", 12.0D, 4.0D, 32.0D);
        cloneSyncComboMaxClones = builder.comment("Maximum number of clones joining a synchronized combo")
                .defineInRange("cloneSyncComboMaxClones", 2, 1, 8);
        cloneSyncComboDamageMult = builder.comment("Damage multiplier for synchronized clone support attacks")
                .defineInRange("cloneSyncComboDamageMultiplier", 0.50D, 0.1D, 1.5D);
        cloneSyncComboCooldownTicks = builder.comment("Per-clone cooldown in ticks for synchronized combos")
                .defineInRange("cloneSyncComboCooldownTicks", 40, 10, 200);
        builder.pop();

        builder.push(ShinobiConfig.CATEGORY_JUTSU);
        jutsuWorldDamage = builder.comment("Allow destructive jutsu terrain/fire effects")
                .define("jutsuWorldDamage", true);
        jutsuDamageMultiplier = builder.comment("Global multiplier applied to jutsu damage")
                .translation("shinobi.configuration.jutsuDamageMultiplier")
                .defineInRange("jutsuDamageMultiplier", 1.0D, 0.1D, 5.0D);
        amaterasuPlaceFire = builder.comment("Allow Amaterasu to place black fire blocks")
                .define("amaterasuPlaceFire", true);
        chibakuBreakBlocks = builder.comment("Allow player-cast Chibaku Tensei to pull up to 28 unprotected soft surface blocks (boss NEVER breaks blocks)")
                .translation("shinobi.configuration.chibakuBreakBlocks")
                .define("chibakuBreakBlocks", false);
        amaterasuDurationTicks = builder.comment("Lifetime in ticks of Amaterasu black fire blocks")
                .defineInRange("amaterasuDurationTicks", 200, 1, 24000);

        kawarimiMinDistance = builder.comment("Kawarimi substitution distance at max mastery")
                .defineInRange("kawarimiMinDistance", 4.0D, 1.0D, 32.0D);
        kawarimiMaxDistance = builder.comment("Kawarimi substitution distance at base mastery")
                .defineInRange("kawarimiMaxDistance", 14.0D, 1.0D, 64.0D);
        kawarimiMinCooldownTicks = builder.comment("Kawarimi cooldown ticks at max mastery")
                .defineInRange("kawarimiMinCooldownTicks", 60, 5, 2400);
        kawarimiMaxCooldownTicks = builder.comment("Kawarimi cooldown ticks at base mastery")
                .defineInRange("kawarimiMaxCooldownTicks", 200, 5, 2400);
        kawarimiMinCastTicks = builder.comment("Kawarimi cast delay ticks at max mastery")
                .defineInRange("kawarimiMinCastTicks", 0, 0, 40);
        kawarimiMaxCastTicks = builder.comment("Kawarimi cast delay ticks at base mastery")
                .defineInRange("kawarimiMaxCastTicks", 6, 0, 40);

        waterLightningDamageMult = builder.comment("Lightning vs wet/water damage multiplier")
                .defineInRange("waterLightningDamageMultiplier", 1.25D, 1.0D, 5.0D);
        waterLightningSlownessTicks = builder.comment("Slowness ticks applied by water+lightning conductivity")
                .defineInRange("waterLightningSlownessTicks", 60, 0, 600);
        earthLightningDamageMult = builder.comment("Lightning vs earth armor/shield multiplier")
                .defineInRange("earthLightningDamageMultiplier", 0.85D, 0.1D, 2.0D);
        windFireSpeedMult = builder.comment("Fireball speed boost from wind interaction")
                .defineInRange("windFireSpeedMultiplier", 1.35D, 1.0D, 3.0D);
        windFireRadiusMult = builder.comment("Fireball blast radius boost from wind interaction")
                .defineInRange("windFireRadiusMultiplier", 1.35D, 1.0D, 3.0D);
        builder.pop();

        builder.push(ShinobiConfig.CATEGORY_WEAPONS);
        paperbombBlockDamage = builder.comment("Allow paper bombs to break blocks")
                .define("paperbombBlockDamage", true);
        paperbombExplosionRadius = builder.comment("Explosion radius of paper bombs")
                .defineInRange("paperbombExplosionRadius", 3.0D, 0.5D, 16.0D);
        kunaiBlockDamage = builder.comment("Allow explosive kunai to break blocks")
                .define("kunaiBlockDamage", false);
        kunaiExplosionRadius = builder.comment("Explosion radius of explosive kunai")
                .defineInRange("kunaiExplosionRadius", 2.0D, 0.5D, 16.0D);
        builder.pop();
    }

    void loadIntoCache() {
        ShinobiConfig.ambushEnabled = ambushEnabled.get();
        ShinobiConfig.ambushCheckIntervalTicks = ambushCheckIntervalTicks.get();
        ShinobiConfig.ambushPlayerCooldownTicks = ambushPlayerCooldownTicks.get();
        ShinobiConfig.ambushChanceMultiplier = ambushChanceMultiplier.get();

        ShinobiConfig.aiLeadAimEnabled = aiLeadAimEnabled.get();
        ShinobiConfig.aiLeadFactorBasicMob = aiLeadFactorBasicMob.get().floatValue();
        ShinobiConfig.aiLeadFactorClone = aiLeadFactorClone.get().floatValue();
        ShinobiConfig.aiLeadFactorEliteBoss = aiLeadFactorEliteBoss.get().floatValue();
        ShinobiConfig.aiWindupStrafeEnabled = aiWindupStrafeEnabled.get();
        ShinobiConfig.aiWindupStrafeSpeed = aiWindupStrafeSpeed.get().floatValue();
        ShinobiConfig.aiAllyLineOfFireCheck = aiAllyLineOfFireCheck.get();
        ShinobiConfig.aiAllyLineOfFireRange = aiAllyLineOfFireRange.get();

        ShinobiConfig.maxActiveClonesPerPlayer = maxActiveClonesPerPlayer.get();
        ShinobiConfig.maxGlobalActiveClones = maxGlobalActiveClones.get();
        ShinobiConfig.cloneFormationRadius = cloneFormationRadius.get();
        ShinobiConfig.cloneHoldMaxDistance = cloneHoldMaxDistance.get();
        ShinobiConfig.clonePatrolMinRadius = clonePatrolMinRadius.get();
        ShinobiConfig.clonePatrolMaxRadius = clonePatrolMaxRadius.get();
        ShinobiConfig.cloneSyncComboEnabled = cloneSyncComboEnabled.get();
        ShinobiConfig.cloneSyncComboRadius = cloneSyncComboRadius.get();
        ShinobiConfig.cloneSyncComboMaxClones = cloneSyncComboMaxClones.get();
        ShinobiConfig.cloneSyncComboDamageMultiplier = cloneSyncComboDamageMult.get().floatValue();
        ShinobiConfig.cloneSyncComboCooldownTicks = cloneSyncComboCooldownTicks.get();

        ShinobiConfig.jutsuWorldDamage = jutsuWorldDamage.get();
        ShinobiConfig.jutsuDamageMultiplier = jutsuDamageMultiplier.get().floatValue();
        ShinobiConfig.amaterasuPlaceFire = amaterasuPlaceFire.get();
        ShinobiConfig.chibakuBreakBlocks = chibakuBreakBlocks.get();
        ShinobiConfig.amaterasuDurationTicks = amaterasuDurationTicks.get();

        ShinobiConfig.kawarimiMinDistance = kawarimiMinDistance.get();
        ShinobiConfig.kawarimiMaxDistance = kawarimiMaxDistance.get();
        ShinobiConfig.kawarimiMinCooldownTicks = kawarimiMinCooldownTicks.get();
        ShinobiConfig.kawarimiMaxCooldownTicks = kawarimiMaxCooldownTicks.get();
        ShinobiConfig.kawarimiMinCastTicks = kawarimiMinCastTicks.get();
        ShinobiConfig.kawarimiMaxCastTicks = kawarimiMaxCastTicks.get();

        ShinobiConfig.waterLightningDamageMultiplier = waterLightningDamageMult.get().floatValue();
        ShinobiConfig.waterLightningSlownessTicks = waterLightningSlownessTicks.get();
        ShinobiConfig.earthLightningDamageMultiplier = earthLightningDamageMult.get().floatValue();
        ShinobiConfig.windFireSpeedMultiplier = windFireSpeedMult.get().floatValue();
        ShinobiConfig.windFireRadiusMultiplier = windFireRadiusMult.get().floatValue();

        ShinobiConfig.paperbombBlockDamage = paperbombBlockDamage.get();
        ShinobiConfig.paperbombExplosionRadius = paperbombExplosionRadius.get().floatValue();
        ShinobiConfig.kunaiBlockDamage = kunaiBlockDamage.get();
        ShinobiConfig.kunaiExplosionRadius = kunaiExplosionRadius.get().floatValue();
    }

    static void resetDefaults() {
        ShinobiConfig.ambushEnabled = true;
        ShinobiConfig.ambushCheckIntervalTicks = 6000;
        ShinobiConfig.ambushPlayerCooldownTicks = 36000;
        ShinobiConfig.ambushChanceMultiplier = 1.0D;

        ShinobiConfig.aiLeadAimEnabled = true;
        ShinobiConfig.aiLeadFactorBasicMob = 0.35F;
        ShinobiConfig.aiLeadFactorClone = 0.45F;
        ShinobiConfig.aiLeadFactorEliteBoss = 0.65F;
        ShinobiConfig.aiWindupStrafeEnabled = true;
        ShinobiConfig.aiWindupStrafeSpeed = 0.45F;
        ShinobiConfig.aiAllyLineOfFireCheck = true;
        ShinobiConfig.aiAllyLineOfFireRange = 3.5D;

        ShinobiConfig.maxActiveClonesPerPlayer = 8;
        ShinobiConfig.maxGlobalActiveClones = 64;
        ShinobiConfig.cloneFormationRadius = 2.8D;
        ShinobiConfig.cloneHoldMaxDistance = 8.0D;
        ShinobiConfig.clonePatrolMinRadius = 5.0D;
        ShinobiConfig.clonePatrolMaxRadius = 12.0D;
        ShinobiConfig.cloneSyncComboEnabled = true;
        ShinobiConfig.cloneSyncComboRadius = 12.0D;
        ShinobiConfig.cloneSyncComboMaxClones = 2;
        ShinobiConfig.cloneSyncComboDamageMultiplier = 0.50F;
        ShinobiConfig.cloneSyncComboCooldownTicks = 40;

        ShinobiConfig.jutsuWorldDamage = true;
        ShinobiConfig.jutsuDamageMultiplier = 1.0F;
        ShinobiConfig.amaterasuPlaceFire = true;
        ShinobiConfig.chibakuBreakBlocks = false;
        ShinobiConfig.amaterasuDurationTicks = 200;

        ShinobiConfig.kawarimiMinDistance = 4.0D;
        ShinobiConfig.kawarimiMaxDistance = 14.0D;
        ShinobiConfig.kawarimiMinCooldownTicks = 60;
        ShinobiConfig.kawarimiMaxCooldownTicks = 200;
        ShinobiConfig.kawarimiMinCastTicks = 0;
        ShinobiConfig.kawarimiMaxCastTicks = 6;

        ShinobiConfig.waterLightningDamageMultiplier = 1.25F;
        ShinobiConfig.waterLightningSlownessTicks = 60;
        ShinobiConfig.earthLightningDamageMultiplier = 0.85F;
        ShinobiConfig.windFireSpeedMultiplier = 1.35F;
        ShinobiConfig.windFireRadiusMultiplier = 1.35F;

        ShinobiConfig.paperbombBlockDamage = true;
        ShinobiConfig.paperbombExplosionRadius = 3.0F;
        ShinobiConfig.kunaiBlockDamage = false;
        ShinobiConfig.kunaiExplosionRadius = 2.0F;
    }
}
