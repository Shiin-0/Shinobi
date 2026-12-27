package com.hamzazengin.shinobi.client.renderer.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

import java.util.function.Function;

/**
 * Variant-aware humanoid mob renderer supporting role skins for {@link ShinobiVillagerEntity}
 * and rank skins ({@code CHUNIN} / {@code JONIN}) for {@link VillageNinjaEntity}.
 */
public class VariantShinobiMobRenderer<T extends Mob>
        extends HumanoidMobRenderer<T, VariantShinobiMobRenderer.VariantRenderState, HumanoidModel<VariantShinobiMobRenderer.VariantRenderState>> {

    public static final class VariantRenderState extends HumanoidRenderState {
        public Identifier textureLocation = DEFAULT_VILLAGE_NINJA;
    }

    public static final Identifier DEFAULT_VILLAGE_NINJA = mobTex("village_ninja");

    public static final Identifier KONOHA_VILLAGER = mobTex("konoha_villager");
    public static final Identifier KONOHA_VILLAGER_ARTISAN = mobTex("konoha_villager_artisan");
    public static final Identifier SUNA_VILLAGER = mobTex("suna_villager");
    public static final Identifier SUNA_VILLAGER_ARTISAN = mobTex("suna_villager_artisan");
    public static final Identifier KIRI_VILLAGER = mobTex("kiri_villager");
    public static final Identifier KIRI_VILLAGER_ARTISAN = mobTex("kiri_villager_artisan");
    public static final Identifier KUMO_VILLAGER = mobTex("kumo_villager");
    public static final Identifier KUMO_VILLAGER_ARTISAN = mobTex("kumo_villager_artisan");
    public static final Identifier IWA_VILLAGER = mobTex("iwa_villager");
    public static final Identifier IWA_VILLAGER_ARTISAN = mobTex("iwa_villager_artisan");

    public static final Identifier KONOHA_NINJA = mobTex("konoha_ninja");
    public static final Identifier KONOHA_NINJA_JONIN = mobTex("konoha_ninja_jonin");
    public static final Identifier SUNA_NINJA = mobTex("suna_ninja");
    public static final Identifier SUNA_NINJA_JONIN = mobTex("suna_ninja_jonin");
    public static final Identifier KIRI_NINJA = mobTex("kiri_ninja");
    public static final Identifier KIRI_NINJA_JONIN = mobTex("kiri_ninja_jonin");
    public static final Identifier KUMO_NINJA = mobTex("kumo_ninja");
    public static final Identifier KUMO_NINJA_JONIN = mobTex("kumo_ninja_jonin");
    public static final Identifier IWA_NINJA = mobTex("iwa_ninja");
    public static final Identifier IWA_NINJA_JONIN = mobTex("iwa_ninja_jonin");

    public static final Identifier KONOHA_SENSEI = mobTex("konoha_sensei");
    public static final Identifier SUNA_SENSEI = mobTex("suna_sensei");
    public static final Identifier KIRI_SENSEI = mobTex("kiri_sensei");
    public static final Identifier KUMO_SENSEI = mobTex("kumo_sensei");
    public static final Identifier IWA_SENSEI = mobTex("iwa_sensei");

    private final Function<T, Identifier> textureResolver;

    public VariantShinobiMobRenderer(EntityRendererProvider.Context context, Function<T, Identifier> textureResolver) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        this.textureResolver = textureResolver;
        this.addLayer(new HumanoidArmorLayer<>(
                this,
                ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new),
                context.getEquipmentRenderer()
        ));
    }

    public static Identifier resolveVillagerTexture(ShinobiVillagerEntity entity) {
        boolean artisan = entity.getRole() == ShinobiVillagerEntity.VillagerRole.ARTISAN;
        return switch (entity.getVillageType()) {
            case SUNA -> artisan ? SUNA_VILLAGER_ARTISAN : SUNA_VILLAGER;
            case KIRI -> artisan ? KIRI_VILLAGER_ARTISAN : KIRI_VILLAGER;
            case KUMO -> artisan ? KUMO_VILLAGER_ARTISAN : KUMO_VILLAGER;
            case IWA -> artisan ? IWA_VILLAGER_ARTISAN : IWA_VILLAGER;
            case KONOHA -> artisan ? KONOHA_VILLAGER_ARTISAN : KONOHA_VILLAGER;
        };
    }

    public static Identifier resolveNinjaTexture(VillageNinjaEntity entity, boolean allowGenericDefault) {
        boolean jonin = entity.isJonin();
        if (allowGenericDefault && !jonin && entity.getVillageType() == VillageNinjaEntity.VillageType.KONOHA) {
            return DEFAULT_VILLAGE_NINJA;
        }
        return switch (entity.getVillageType()) {
            case SUNA -> jonin ? SUNA_NINJA_JONIN : SUNA_NINJA;
            case KIRI -> jonin ? KIRI_NINJA_JONIN : KIRI_NINJA;
            case KUMO -> jonin ? KUMO_NINJA_JONIN : KUMO_NINJA;
            case IWA -> jonin ? IWA_NINJA_JONIN : IWA_NINJA;
            case KONOHA -> jonin ? KONOHA_NINJA_JONIN : KONOHA_NINJA;
        };
    }

    public static Identifier resolveSenseiTexture(com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity entity) {
        return switch (entity.getVillage()) {
            case SUNA -> SUNA_SENSEI;
            case KIRI -> KIRI_SENSEI;
            case KUMO -> KUMO_SENSEI;
            case IWA -> IWA_SENSEI;
            case KONOHA -> KONOHA_SENSEI;
        };
    }

    @Override
    public VariantRenderState createRenderState() {
        return new VariantRenderState();
    }

    @Override
    public void extractRenderState(T entity, VariantRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.textureLocation = this.textureResolver.apply(entity);
    }

    @Override
    public Identifier getTextureLocation(VariantRenderState state) {
        return state.textureLocation != null ? state.textureLocation : DEFAULT_VILLAGE_NINJA;
    }

    private static Identifier mobTex(String name) {
        return Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/mob/" + name + ".png");
    }
}
