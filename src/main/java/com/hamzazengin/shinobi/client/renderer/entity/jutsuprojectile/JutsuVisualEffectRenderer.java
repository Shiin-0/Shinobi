package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.VisualState;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * Modular O(1)-dispatched renderer for all 30 JutsuVisualEffectEntity visual types.
 * Delegates rendering to focused sub-renderers while preserving 100% visual and shader parity.
 */
public class JutsuVisualEffectRenderer extends EntityRenderer<JutsuVisualEffectEntity, JutsuVisualEffectRenderer.VisualEffectRenderState> {

    public static final int VISUAL_TYPE_COUNT = 30;

    public static final Identifier TEX_KIRIN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/kirin_dragon.png");
    public static final Identifier TEX_WOOD = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/wood_prison.png");
    public static final Identifier TEX_BONE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/bone_forest.png");
    public static final Identifier TEX_RASENGAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/rasengan_sphere.png");
    public static final Identifier TEX_CHIDORI = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/chidori_burst.png");
    public static final Identifier TEX_WATER = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/water_vortex.png");
    public static final Identifier TEX_WIND = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/wind_shockwave.png");
    public static final Identifier TEX_AMATERASU = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/amaterasu_flame.png");
    public static final Identifier TEX_SHADOW = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shadow_bind.png");
    public static final Identifier TEX_EARTH = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/earth_wall.png");
    public static final Identifier TEX_STONE_SPIKES = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/stone_spikes.png");
    public static final Identifier TEX_ADAMANTINE_CHAINS = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/adamantine_chains.png");
    public static final Identifier TEX_ASH_CLOUD = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/ash_cloud.png");
    public static final Identifier TEX_WATER_WALL = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/water_wall.png");
    public static final Identifier TEX_CHAKRA_SCALPEL = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/chakra_scalpel.png");
    public static final Identifier TEX_HAKKE_KAITEN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/hakke_kaiten.png");
    public static final Identifier TEX_SHADOW_STRANGLE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shadow_strangle.png");
    public static final Identifier TEX_DEEP_FOREST = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/deep_forest.png");
    public static final Identifier TEX_CHAKRA_TRANSFER = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/chakra_transfer.png");
    public static final Identifier TEX_HIRAISHIN_SLASH = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/hiraishin_slash.png");
    public static final Identifier TEX_SHINRA_TENSEI = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shinra_tensei.png");
    public static final Identifier TEX_SUSANOO_SLASH = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/susanoo_slash.png");
    public static final Identifier TEX_BAGUA_64_PALMS = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/eight_trigrams_bagua.png");
    public static final Identifier TEX_SHADOW_SEWING = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shadow_sewing_needle.png");
    public static final Identifier TEX_FOUR_VIOLET_FLAMES = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/four_violet_flames.png");
    public static final Identifier TEX_BRACKEN_DANCE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/bracken_dance.png");
    static final Identifier TEX_CHIBAKU_CORE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/chibaku_core.png");

    private static final Vector3f UP_AXIS = new Vector3f(0.0F, 1.0F, 0.0F);
    private static final Identifier[] TEXTURE_BY_TYPE = new Identifier[VISUAL_TYPE_COUNT];
    private static final boolean[] CUTOUT_BY_TYPE = new boolean[VISUAL_TYPE_COUNT];
    private static final boolean[] FULL_BRIGHT_BY_TYPE = new boolean[VISUAL_TYPE_COUNT];

    static {
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON] = TEX_KIRIN;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_WOOD_PRISON] = TEX_WOOD;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_BONE_FOREST] = TEX_BONE;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE] = TEX_RASENGAN;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_CHIDORI_BURST] = TEX_CHIDORI;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_WATER_VORTEX] = TEX_WATER;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_WIND_SHOCKWAVE] = TEX_WIND;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_AMATERASU_PILLAR] = TEX_AMATERASU;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_SHADOW_BIND] = TEX_SHADOW;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_EARTH_WALL] = TEX_EARTH;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_STONE_SPIKES] = TEX_STONE_SPIKES;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_ADAMANTINE_CHAINS] = TEX_ADAMANTINE_CHAINS;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_ASH_CLOUD] = TEX_ASH_CLOUD;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_WATER_WALL] = TEX_WATER_WALL;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN] = TEX_HAKKE_KAITEN;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_SHADOW_STRANGLE] = TEX_SHADOW_STRANGLE;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_DEEP_FOREST] = TEX_DEEP_FOREST;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_CHAKRA_TRANSFER] = TEX_CHAKRA_TRANSFER;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH] = TEX_HIRAISHIN_SLASH;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI] = TEX_SHINRA_TENSEI;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH] = TEX_SUSANOO_SLASH;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS] = TEX_BAGUA_64_PALMS;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_SHADOW_SEWING] = TEX_SHADOW_SEWING;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES] = TEX_FOUR_VIOLET_FLAMES;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE] = TEX_BRACKEN_DANCE;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE] = TEX_CHIBAKU_CORE;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_BOSS_SHINRA_TELEGRAPH] = TEX_SHINRA_TENSEI;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_BOSS_BANSHO_TELEGRAPH] = TEX_CHIBAKU_CORE;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE] = TEX_SHINRA_TENSEI;
        TEXTURE_BY_TYPE[JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL] = TEX_CHIBAKU_CORE;

        CUTOUT_BY_TYPE[JutsuVisualEffectEntity.TYPE_EARTH_WALL] = true;
        CUTOUT_BY_TYPE[JutsuVisualEffectEntity.TYPE_STONE_SPIKES] = true;
        CUTOUT_BY_TYPE[JutsuVisualEffectEntity.TYPE_BONE_FOREST] = true;
        CUTOUT_BY_TYPE[JutsuVisualEffectEntity.TYPE_WOOD_PRISON] = true;
        CUTOUT_BY_TYPE[JutsuVisualEffectEntity.TYPE_DEEP_FOREST] = true;

        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_CHIDORI_BURST] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_AMATERASU_PILLAR] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_ADAMANTINE_CHAINS] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_ASH_CLOUD] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_CHAKRA_TRANSFER] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS] = true;
        FULL_BRIGHT_BY_TYPE[JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES] = true;
    }

    private final JutsuEffectSubRenderer[] dispatchTable = new JutsuEffectSubRenderer[VISUAL_TYPE_COUNT];

    public static class VisualEffectRenderState extends EntityRenderState {
        public int visualType;
        public float effectYaw;
        public float age;
        public float progress;
        public float visualScale = 1.0F;
        public double dxOrigin;
        public double dyOrigin;
        public double dzOrigin;
        public boolean hasOriginOffset;
        public float biomeR = 0.42F;
        public float biomeG = 0.41F;
        public float biomeB = 0.45F;
        public final MovingBlockRenderState[] chibakuBlocks = new MovingBlockRenderState[]{
                new MovingBlockRenderState(),
                new MovingBlockRenderState(),
                new MovingBlockRenderState()
        };
    }

    public JutsuVisualEffectRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        new ElementalVisualSubRenderer(ctx).registerHandlers(this.dispatchTable);
        new ClanAndSealVisualSubRenderer(ctx).registerHandlers(this.dispatchTable);
        new RinneganGravityVisualSubRenderer(ctx).registerHandlers(this.dispatchTable);
        ChibakuCoreVisualSubRenderer.registerHandlers(this.dispatchTable);
    }

    @Override
    public VisualEffectRenderState createRenderState() {
        return new VisualEffectRenderState();
    }

    @Override
    public void extractRenderState(JutsuVisualEffectEntity entity, VisualEffectRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float maxLife = Math.max(1.0F, (float) entity.getMaxLife());
        state.visualType = entity.getVisualType();
        state.effectYaw = entity.getEffectYaw();
        state.age = age;
        state.progress = Mth.clamp(age / maxLife, 0.0F, 1.0F);
        state.visualScale = entity.getVisualScale();
        var origin = entity.getOriginPos();
        if (state.visualType == JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE) {
            if (origin.lengthSqr() > 1.0E-4D) {
                state.biomeR = Mth.clamp((float) origin.x, 0.0F, 1.0F);
                state.biomeG = Mth.clamp((float) origin.y, 0.0F, 1.0F);
                state.biomeB = Mth.clamp((float) origin.z, 0.0F, 1.0F);
            } else {
                state.biomeR = 0.42F;
                state.biomeG = 0.41F;
                state.biomeB = 0.45F;
            }
            var pal = ChibakuTenseiRules.resolvePaletteFromRgb(state.biomeR, state.biomeG, state.biomeB);
            BlockState[] blocks = ChibakuCoreVisualSubRenderer.resolvePaletteBlocks(pal);
            Level level = entity.level();
            BlockPos bp = entity.blockPosition();
            for (int i = 0; i < 3; i++) {
                MovingBlockRenderState mbrs = state.chibakuBlocks[i];
                mbrs.randomSeedPos = bp;
                mbrs.blockPos = bp;
                mbrs.blockState = blocks[i];
                mbrs.biome = level.getBiome(bp);
                if (level instanceof ClientLevel clientLevel) {
                    mbrs.cardinalLighting = clientLevel.cardinalLighting();
                }
                mbrs.lightEngine = level.getLightEngine();
            }
        } else {
            state.biomeR = 0.42F;
            state.biomeG = 0.41F;
            state.biomeB = 0.45F;
        }
        if ((state.visualType == JutsuVisualEffectEntity.TYPE_SHADOW_SEWING
                || state.visualType == JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL)
                && origin.lengthSqr() > 1.0E-4D) {
            state.dxOrigin = origin.x - entity.getX();
            state.dyOrigin = origin.y - entity.getY();
            state.dzOrigin = origin.z - entity.getZ();
            state.hasOriginOffset = true;
        } else {
            state.hasOriginOffset = false;
        }
    }

    @Override
    public void submit(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        int type = state.visualType;
        if (type >= 0 && type < VISUAL_TYPE_COUNT) {
            JutsuEffectSubRenderer subRenderer = this.dispatchTable[type];
            if (subRenderer != null) {
                Identifier tex = TEXTURE_BY_TYPE[type];
                RenderType renderType = CUTOUT_BY_TYPE[type]
                        ? RenderTypes.entityCutout(tex)
                        : RenderTypes.entityTranslucentCull(tex);
                poseStack.pushPose();
                try {
                    poseStack.rotateDegrees(Axis.YP, 180.0F - state.effectYaw);
                    float fadeOut = RenderMathUtil.fadeOut(state.progress, 0.82F);
                    int fullBright = RenderMathUtil.FULL_BRIGHT;
                    int solidLight = RenderMathUtil.clampMinLight(state.lightCoords, RenderMathUtil.MIN_AMBIENT_LIGHT);
                    VisualState visualState = new VisualState(state.age, state.progress);
                    RenderType eyesType = RenderTypes.eyes(tex);
                    subRenderer.submit(state, poseStack, submitNodeCollector, renderType, eyesType,
                            visualState, fadeOut, fullBright, solidLight);
                } finally {
                    poseStack.popPose();
                }
            }
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }

    public static boolean isSupportedVisualType(int type) {
        return type >= 0 && type < VISUAL_TYPE_COUNT && TEXTURE_BY_TYPE[type] != null;
    }

    public static Identifier getTextureLocation(int type) {
        if (type >= 0 && type < VISUAL_TYPE_COUNT) {
            Identifier tex = TEXTURE_BY_TYPE[type];
            if (tex != null) {
                return tex;
            }
        }
        return TEX_RASENGAN;
    }

    public static boolean isCutoutVisualType(int type) {
        return type >= 0 && type < VISUAL_TYPE_COUNT && CUTOUT_BY_TYPE[type];
    }

    public static boolean isFullBrightVisualType(int type) {
        return type >= 0 && type < VISUAL_TYPE_COUNT && FULL_BRIGHT_BY_TYPE[type];
    }

    /**
     * Pure quaternion rotating the torus ring normal (+Y) onto the normalized target-to-caster pull axis.
     */
    public static Quaternionf computePullAxisRotation(double dx, double dy, double dz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-5D) {
            return new Quaternionf();
        }
        Vector3f target = new Vector3f((float) (dx / len), (float) (dy / len), (float) (dz / len));
        return new Quaternionf().rotationTo(UP_AXIS, target);
    }

    /**
     * Pure culling box resolver guaranteeing wide-area 3D jutsu visuals are never
     * frustum-culled when the player stands inside or looks away from the entity center.
     */
    public static AABB computeCullingBox(int visualType,
                                         Vec3 pos,
                                         @Nullable Vec3 originPos,
                                         AABB defaultBox) {
        return switch (visualType) {
            case JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES -> new AABB(
                    pos.x - 9.5D, pos.y - 1.0D, pos.z - 9.5D,
                    pos.x + 9.5D, pos.y + 11.0D, pos.z + 9.5D);
            case JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE -> new AABB(
                    pos.x - 10.5D, pos.y - 1.0D, pos.z - 10.5D,
                    pos.x + 10.5D, pos.y + 9.0D, pos.z + 10.5D);
            case JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS -> new AABB(
                    pos.x - 9.0D, pos.y - 1.0D, pos.z - 9.0D,
                    pos.x + 9.0D, pos.y + 5.0D, pos.z + 9.0D);
            case JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE -> new AABB(
                    pos.x - 22.0D, pos.y - 4.0D, pos.z - 22.0D,
                    pos.x + 22.0D, pos.y + 32.0D, pos.z + 22.0D);
            case JutsuVisualEffectEntity.TYPE_BOSS_SHINRA_TELEGRAPH,
                 JutsuVisualEffectEntity.TYPE_BOSS_BANSHO_TELEGRAPH -> new AABB(
                    pos.x - 10.0D, pos.y - 1.0D, pos.z - 10.0D,
                    pos.x + 10.0D, pos.y + 4.0D, pos.z + 10.0D);
            case JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE -> new AABB(
                    pos.x - 12.5D, pos.y - 2.0D, pos.z - 12.5D,
                    pos.x + 12.5D, pos.y + 12.5D, pos.z + 12.5D);
            case JutsuVisualEffectEntity.TYPE_SHADOW_SEWING,
                 JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL -> {
                if (originPos != null && originPos.lengthSqr() > 1.0E-4D) {
                    double pad = visualType == JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL ? 3.0D : 2.5D;
                    double minX = Math.min(pos.x, originPos.x) - pad;
                    double minY = Math.min(pos.y, originPos.y) - pad;
                    double minZ = Math.min(pos.z, originPos.z) - pad;
                    double maxX = Math.max(pos.x, originPos.x) + pad;
                    double maxY = Math.max(pos.y, originPos.y) + pad + 2.0D;
                    double maxZ = Math.max(pos.z, originPos.z) + pad;
                    yield new AABB(minX, minY, minZ, maxX, maxY, maxZ);
                }
                yield new AABB(
                        pos.x - 3.0D, pos.y - 1.0D, pos.z - 3.0D,
                        pos.x + 3.0D, pos.y + 4.5D, pos.z + 3.0D);
            }
            default -> defaultBox;
        };
    }

    @Override
    protected AABB getBoundingBoxForCulling(JutsuVisualEffectEntity entity, float partialTick) {
        return computeCullingBox(entity.getVisualType(), entity.position(), entity.getOriginPos(),
                super.getBoundingBoxForCulling(entity, partialTick));
    }

    @Override
    protected int getBlockLightLevel(JutsuVisualEffectEntity entity, BlockPos pos) {
        if (isFullBrightVisualType(entity.getVisualType())) {
            return 15;
        }
        return super.getBlockLightLevel(entity, pos);
    }
}
