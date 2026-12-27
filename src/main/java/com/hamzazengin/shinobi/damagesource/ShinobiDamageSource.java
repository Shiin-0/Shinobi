package com.hamzazengin.shinobi.damagesource;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Registry keys and {@link DamageSource} factories for Shinobi custom damage types.
 */
public class ShinobiDamageSource {

    public static final ResourceKey<DamageType> JUTSU_PROJECTILE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jutsu_projectile"));

    public static final ResourceKey<DamageType> FIREBALL =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball"));

    public static final ResourceKey<DamageType> AMATERASU =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "amaterasu"));

    public static final ResourceKey<DamageType> RASENSHURIKEN =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasenshuriken"));

    public static DamageSource jutsuProjectile(Entity directEntity, @Nullable Entity causingEntity) {
        return create(directEntity.level(), JUTSU_PROJECTILE, directEntity, causingEntity);
    }

    public static DamageSource fireball(Entity directEntity, @Nullable Entity causingEntity) {
        return create(directEntity.level(), FIREBALL, directEntity, causingEntity);
    }

    public static DamageSource amaterasu(Level level, @Nullable Entity causingEntity) {
        return create(level, AMATERASU, null, causingEntity);
    }

    public static DamageSource amaterasu(Level level, @Nullable Entity directEntity, @Nullable Entity causingEntity) {
        return create(level, AMATERASU, directEntity, causingEntity);
    }

    public static DamageSource rasenshuriken(Entity directEntity, @Nullable Entity causingEntity) {
        return create(directEntity.level(), RASENSHURIKEN, directEntity, causingEntity);
    }

    public static DamageSource create(Level level, ResourceKey<DamageType> key,
                                      @Nullable Entity directEntity, @Nullable Entity causingEntity) {
        Holder<DamageType> typeHolder = level.registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(key);
        return new DamageSource(typeHolder, directEntity, causingEntity);
    }
}
