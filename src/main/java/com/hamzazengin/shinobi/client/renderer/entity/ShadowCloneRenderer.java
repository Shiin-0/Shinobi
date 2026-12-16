package com.hamzazengin.shinobi.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.client.renderer.NarutoRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.layers.ArmoredSusanooLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.ByakugoSealLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.JutsuHandAuraLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.SharinganEyesLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.SusanooRibcageLayer;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.UUID;

/**
 * Renders Shadow Clones with the owner player's custom skin, Steve (wide) or Alex (slim) model,
 * and equipped armor, held items, Sharingan/Byakugan/Rinnegan/Sage eyes, Susanoo, Byakugo Seal, and hand/aura effects.
 * Uses a dedicated {@link ShadowCloneRenderState} extending {@link HumanoidRenderState} (NOT {@code AvatarRenderState})
 * so {@code EntityRenderDispatcher} routes directly to this renderer instead of vanilla {@code AvatarRenderer}.
 */
public class ShadowCloneRenderer extends HumanoidMobRenderer<
        ShadowCloneEntity,
        ShadowCloneRenderer.ShadowCloneRenderState,
        HumanoidModel<ShadowCloneRenderer.ShadowCloneRenderState>> {

    private static final SharinganAbility.SharinganStage[] SHARINGAN_STAGES = SharinganAbility.SharinganStage.values();

    public static class ShadowCloneRenderState extends HumanoidRenderState {
        public PlayerSkin skin = DefaultPlayerSkin.getDefaultSkin();
        public boolean isSlim = false;
    }

    private final HumanoidModel<ShadowCloneRenderState> defaultModel;
    private final HumanoidModel<ShadowCloneRenderState> slimModel;

    public ShadowCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        this.defaultModel = this.getModel();
        this.slimModel = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM));

        this.addLayer(new HumanoidArmorLayer<>(
                this,
                ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new),
                context.getEquipmentRenderer()
        ));
        this.addLayer(new SharinganEyesLayer<>(this));
        this.addLayer(new ByakugoSealLayer<>(this, context.getModelSet()));
        this.addLayer(new SusanooRibcageLayer<>(this, context.getModelSet()));
        this.addLayer(new ArmoredSusanooLayer<>(this, context.getModelSet()));
        this.addLayer(new JutsuHandAuraLayer<>(this, context.getModelSet()));
    }

    @Override
    public ShadowCloneRenderState createRenderState() {
        return new ShadowCloneRenderState();
    }

    @Override
    public void extractRenderState(ShadowCloneEntity entity, ShadowCloneRenderState state, float partialTick) {
        if (entity == null || state == null) {
            return;
        }
        super.extractRenderState(entity, state, partialTick);
        state.skin = resolveSkin(entity);
        state.isSlim = (state.skin != null && state.skin.model() == PlayerModelType.SLIM) || entity.isSlim();

        state.setRenderData(
                NarutoRenderEvents.NINJA_RENDER_DATA_KEY,
                createNinjaRenderStateData(entity)
        );
    }

    public static NarutoRenderEvents.NinjaRenderStateData createNinjaRenderStateData(ShadowCloneEntity entity) {
        if (entity == null) {
            return new NarutoRenderEvents.NinjaRenderStateData(false, false, false, false, null, false, "", false, false, false, false, 0, false);
        }
        return createNinjaRenderStateData(
                entity.getActiveAbilitiesSnapshot(),
                entity.getSharinganStage(),
                entity.getHachimonGate(),
                entity.getSageModeStage(),
                entity.getActiveHandJutsu(),
                entity.isStandingOnWaterSurface()
        );
    }

    public static NarutoRenderEvents.NinjaRenderStateData createNinjaRenderStateData(
            java.util.Set<String> activeAbilities,
            int sharinganStage,
            int hachimonGate,
            int sageModeStage,
            String activeHandJutsu) {
        return createNinjaRenderStateData(activeAbilities, sharinganStage, hachimonGate, sageModeStage, activeHandJutsu, false);
    }

    public static NarutoRenderEvents.NinjaRenderStateData createNinjaRenderStateData(
            java.util.Set<String> activeAbilities,
            int sharinganStage,
            int hachimonGate,
            int sageModeStage,
            String activeHandJutsu,
            boolean standingOnWater) {
        boolean rinnegan = hasAbility(activeAbilities, "rinnegan");
        boolean sharingan = !rinnegan && (hasAbility(activeAbilities, "sharingan") || sharinganStage > 0);
        boolean byakugan = !rinnegan && !sharingan && hasAbility(activeAbilities, "byakugan");
        Identifier eyeTexture = null;
        if (rinnegan) {
            eyeTexture = com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility.RINNEGAN_EYES_TEXTURE;
        } else if (sharingan) {
            int stageIdx = Math.max(0, Math.min(SHARINGAN_STAGES.length - 1, sharinganStage - 1));
            eyeTexture = SHARINGAN_STAGES[stageIdx].getTexture();
        }
        boolean susanoo = hasAbility(activeAbilities, "susanoo_ribcage");
        boolean armoredSusanoo = hasAbility(activeAbilities, "armored_susanoo");
        boolean byakugoSeal = hasAbility(activeAbilities, "byakugo_seal");
        boolean hasEightGatesDeath = hasAbility(activeAbilities, "eight_gates_death") || hachimonGate >= 8;
        boolean hasEightGates = hasAbility(activeAbilities, "eight_gates") || hasEightGatesDeath || hachimonGate > 0;
        boolean hasWaterWalk = standingOnWater || hasAbility(activeAbilities, "water_walk");
        boolean hasSageMode = hasAbility(activeAbilities, "sage_mode") || sageModeStage > 0;
        int resolvedSageStage = hasSageMode ? Math.max(1, Math.min(3, sageModeStage)) : 0;

        return new NarutoRenderEvents.NinjaRenderStateData(
                susanoo,
                armoredSusanoo,
                byakugoSeal,
                sharingan,
                eyeTexture,
                byakugan,
                activeHandJutsu != null ? activeHandJutsu : "",
                hasEightGates,
                hasEightGatesDeath,
                hasWaterWalk,
                hasSageMode,
                resolvedSageStage,
                rinnegan
        );
    }

    private static final java.util.Map<String, String> PREFIXED_ABILITY_IDS = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean hasAbility(java.util.Set<String> activeAbilities, String path) {
        if (activeAbilities == null || activeAbilities.isEmpty() || path == null || path.isEmpty()) {
            return false;
        }
        String prefixed = PREFIXED_ABILITY_IDS.computeIfAbsent(path,
                p -> com.hamzazengin.shinobi.ShinobiMod.MOD_ID + ":" + p);
        return activeAbilities.contains(path) || activeAbilities.contains(prefixed);
    }

    private PlayerSkin resolveSkin(ShadowCloneEntity entity) {
        if (entity == null) {
            return DefaultPlayerSkin.getDefaultSkin();
        }
        UUID ownerUUID = entity.getOwnerUUID();
        if (ownerUUID != null) {
            if (entity.level() != null) {
                Player p = entity.level().getPlayerByUUID(ownerUUID);
                if (p instanceof ClientAvatarEntity avatar && avatar.getSkin() != null) {
                    return avatar.getSkin();
                }
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getConnection() != null) {
                PlayerInfo info = mc.getConnection().getPlayerInfo(ownerUUID);
                if (info != null && info.getSkin() != null) {
                    return info.getSkin();
                }
            }
            PlayerSkin defaultSkin = DefaultPlayerSkin.get(ownerUUID);
            if (defaultSkin != null && entity.isSlim() && defaultSkin.model() != PlayerModelType.SLIM) {
                return new PlayerSkin(defaultSkin.body(), defaultSkin.cape(), defaultSkin.elytra(), PlayerModelType.SLIM, defaultSkin.secure());
            }
            if (defaultSkin != null) {
                return defaultSkin;
            }
        }
        return DefaultPlayerSkin.getDefaultSkin();
    }

    @Override
    public void submit(ShadowCloneRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        if (state == null) {
            return;
        }
        this.model = state.isSlim ? this.slimModel : this.defaultModel;
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }

    @Override
    public Identifier getTextureLocation(ShadowCloneRenderState state) {
        PlayerSkin skin = (state != null && state.skin != null) ? state.skin : DefaultPlayerSkin.getDefaultSkin();
        if (skin == null || skin.body() == null || skin.body().texturePath() == null) {
            return DefaultPlayerSkin.getDefaultSkin().body().texturePath();
        }
        return skin.body().texturePath();
    }
}
