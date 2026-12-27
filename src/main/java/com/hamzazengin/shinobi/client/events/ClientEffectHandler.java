package com.hamzazengin.shinobi.client.events;

import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Client-only handler for lightweight S2C jutsu particle and visual effects.
 */
public class ClientEffectHandler {

    public static void handleJutsuEffect(ClientJutsuEffectPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) {
            return;
        }
        if (mc.options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        Vec3 pos = msg.position;
        Vec3 camPos = mc.getCameraEntity() != null
                ? mc.getCameraEntity().position()
                : (mc.player != null ? mc.player.position() : pos);
        if (camPos.distanceToSqr(pos) > 4096.0D) {
            return;
        }
        ClientLevel level = mc.level;

        RandomSource rand = level.getRandom();
        Vec3 dir = msg.direction.lengthSqr() > 1e-6 ? msg.direction.normalize() : new Vec3(0, 1, 0);
        float rawScale = Math.max(0.1f, Math.min(msg.scale, 36.0f));
        float scale = Math.min(rawScale, 10.0f);

        String path = msg.effectId.getPath();
        if ("hakke_kusho".equals(path)) {
            DustParticleOptions coloredDust = new DustParticleOptions(ARGB.opaque(msg.colorHex), Math.min(2.5f, scale));
            for (int i = 0; i < 16; i++) {
                double dist = 0.8 + i * 0.75 * scale;
                Vec3 p = pos.add(dir.scale(dist));
                level.addParticle(coloredDust,
                        p.x + (rand.nextDouble() - 0.5) * 0.4,
                        p.y + (rand.nextDouble() - 0.5) * 0.4,
                        p.z + (rand.nextDouble() - 0.5) * 0.4,
                        dir.x * 0.15, dir.y * 0.15, dir.z * 0.15);
            }
        } else if ("wind_breaker".equals(path)) {
            for (int i = 0; i < 24; i++) {
                double spread = 0.35 * scale;
                level.addParticle(ParticleTypes.CLOUD,
                        pos.x + (rand.nextDouble() - 0.5) * spread,
                        pos.y + (rand.nextDouble() - 0.5) * spread,
                        pos.z + (rand.nextDouble() - 0.5) * spread,
                        dir.x * 0.45 * scale, dir.y * 0.45 * scale, dir.z * 0.45 * scale);
            }
        } else if ("kirin_impact".equals(path)) {
            DustParticleOptions coloredDust = new DustParticleOptions(ARGB.opaque(msg.colorHex), Math.min(2.5f, scale));
            for (int i = 0; i < 30; i++) {
                double angle = (2.0 * Math.PI * i) / 30.0;
                double vx = Math.cos(angle) * 0.45 * scale;
                double vz = Math.sin(angle) * 0.45 * scale;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.25, pos.z, vx, 0.15, vz);
                level.addParticle(coloredDust, pos.x + vx, pos.y + 0.2, pos.z + vz, 0.0, 0.05, 0.0);
            }
        } else if ("shinra_tensei_ring".equals(path)) {
            int tickIndex = msg.colorHex;
            int ringPoints = Math.max(12, (int) Math.round(rawScale * 2.0D));
            for (int i = 0; i < ringPoints; i++) {
                double angle = (2.0D * Math.PI * i) / ringPoints;
                double px = pos.x + Math.cos(angle) * rawScale;
                double pz = pos.z + Math.sin(angle) * rawScale;
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        px + (rand.nextDouble() - 0.5D) * 0.2D,
                        pos.y + 0.3D + (rand.nextDouble() - 0.5D) * 0.25D,
                        pz + (rand.nextDouble() - 0.5D) * 0.2D,
                        0.0D, 0.04D, 0.0D);
                if ((i + tickIndex) % 3 == 0) {
                    level.addParticle(ParticleTypes.EXPLOSION,
                            px + (rand.nextDouble() - 0.5D) * 0.1D,
                            pos.y + 0.5D + (rand.nextDouble() - 0.5D) * 0.1D,
                            pz + (rand.nextDouble() - 0.5D) * 0.1D,
                            0.0D, 0.0D, 0.0D);
                }
            }
        } else if ("fireball_impact_ring".equals(path)) {
            boolean isMini = msg.colorHex != 0;
            int count = isMini ? 10 : 24;
            for (int i = 0; i < count; i++) {
                double angle = (Math.PI * 2.0D * i) / count;
                double px = pos.x + Math.cos(angle) * rawScale;
                double pz = pos.z + Math.sin(angle) * rawScale;
                level.addParticle(ParticleTypes.FLAME,
                        px + (rand.nextDouble() - 0.5D) * 0.05D,
                        pos.y + 0.2D + (rand.nextDouble() - 0.5D) * 0.08D,
                        pz + (rand.nextDouble() - 0.5D) * 0.05D,
                        0.0D, 0.02D, 0.0D);
            }
        } else if ("elemental_burst".equals(path)) {
            DustParticleOptions burstDust = new DustParticleOptions(ARGB.opaque(msg.colorHex), Math.min(2.2f, scale));
            for (int i = 0; i < 24; i++) {
                double angle = (2.0 * Math.PI * i) / 24.0;
                double vx = Math.cos(angle) * 0.35 * scale;
                double vz = Math.sin(angle) * 0.35 * scale;
                level.addParticle(burstDust,
                        pos.x + vx * 0.4, pos.y + (rand.nextDouble() - 0.5) * 0.4, pos.z + vz * 0.4,
                        vx * 0.25, 0.08 + rand.nextDouble() * 0.08, vz * 0.25);
                level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                        pos.x, pos.y, pos.z,
                        vx * 0.6, 0.12 + rand.nextDouble() * 0.1, vz * 0.6);
            }
        } else if ("hand_seal_spark".equals(path)) {
            if (com.hamzazengin.shinobi.config.ShinobiConfig.enableHandSealRhythm
                    && mc.player != null && mc.player.getEyePosition().distanceToSqr(pos) <= 6.25D) {
                int beats = scale >= 0.9F ? 3 : 2;
                HandSealRhythmManager.trigger(msg.colorHex, beats,
                        beats == 3 ? 320L : HandSealRhythmManager.DEFAULT_VISUAL_DURATION_MS);
            }
            DustParticleOptions sparkDust = new DustParticleOptions(ARGB.opaque(msg.colorHex), 0.65f);
            for (int i = 0; i < 12; i++) {
                double ox = (rand.nextDouble() - 0.5) * 0.25 * scale;
                double oy = (rand.nextDouble() - 0.5) * 0.25 * scale;
                double oz = (rand.nextDouble() - 0.5) * 0.25 * scale;
                level.addParticle(sparkDust,
                        pos.x + ox, pos.y + oy, pos.z + oz,
                        ox * 0.35, 0.04 + rand.nextDouble() * 0.05, oz * 0.35);
            }
        } else if ("rasenshuriken_vortex".equals(path)) {
            BlockState surfaceState = Block.stateById(msg.colorHex);
            if (surfaceState.isAir()) {
                surfaceState = Blocks.DIRT.defaultBlockState();
            }
            BlockParticleOption dustOption = new BlockParticleOption(ParticleTypes.BLOCK, surfaceState);
            for (int i = 0; i < 36; i++) {
                double angle = (2.0 * Math.PI * i) / 18.0 + rand.nextDouble() * 0.35;
                double radius = (0.6 + (i / 18.0) * 1.4) * scale;
                double px = pos.x + Math.cos(angle) * radius;
                double pz = pos.z + Math.sin(angle) * radius;
                double py = pos.y + 0.1 + rand.nextDouble() * 0.6;
                double tangentX = -Math.sin(angle) * 0.32 * scale;
                double tangentZ = Math.cos(angle) * 0.32 * scale;
                level.addParticle(dustOption, px, py, pz, tangentX, 0.22 + rand.nextDouble() * 0.28, tangentZ);
                if (i % 2 == 0) {
                    level.addParticle(ParticleTypes.CLOUD, px, py + 0.3, pz, tangentX * 0.8, 0.14 + rand.nextDouble() * 0.16, tangentZ * 0.8);
                }
            }
            for (int i = 0; i < 6; i++) {
                double angle = (2.0 * Math.PI * i) / 6.0;
                level.addParticle(ParticleTypes.SWEEP_ATTACK,
                        pos.x + Math.cos(angle) * scale, pos.y + 0.5 + rand.nextDouble() * 1.2, pos.z + Math.sin(angle) * scale,
                        0.0, 0.05, 0.0);
            }
        } else if ("mystical_palm".equals(path)) {
            DustParticleOptions healDust = new DustParticleOptions(ARGB.opaque(msg.colorHex), 1.05f);
            for (int i = 0; i < 16; i++) {
                double angle = (2.0 * Math.PI * i) / 16.0;
                double radius = 0.55 * scale;
                double px = pos.x + Math.cos(angle) * radius;
                double pz = pos.z + Math.sin(angle) * radius;
                double py = pos.y + (rand.nextDouble() - 0.3) * 0.8;
                level.addParticle(healDust, px, py, pz, 0.0, 0.06, 0.0);
                if (i % 4 == 0) {
                    level.addParticle(ParticleTypes.HAPPY_VILLAGER, px, py + 0.2, pz, 0.0, 0.08, 0.0);
                }
            }
        } else if ("boss_telegraph_ring".equals(path)) {
            int points = Math.max(8, Math.min(32, msg.colorHex > 0 ? msg.colorHex : 12));
            DustParticleOptions warningDust = new DustParticleOptions(0xFFFFB820, 1.35F);
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D * i) / points;
                double px = pos.x + Math.cos(angle) * rawScale;
                double pz = pos.z + Math.sin(angle) * rawScale;
                level.addParticle(warningDust, px, pos.y, pz, 0.0D, 0.02D, 0.0D);
                if (i % 2 == 0) {
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, pos.y + 0.15D, pz, 0.0D, 0.04D, 0.0D);
                }
            }
        } else if ("kirin_storm_bolt".equals(path)) {
            for (double y = pos.y; y < pos.y + 25.0D; y += 0.75D) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                        pos.x + (rand.nextDouble() - 0.5D) * 0.6D,
                        y,
                        pos.z + (rand.nextDouble() - 0.5D) * 0.6D,
                        0.0D, 0.08D, 0.0D);
            }
            for (int i = 0; i < 20; i++) {
                double angle = (2.0D * Math.PI / 20.0D) * i;
                double vx = Math.cos(angle) * 0.35D;
                double vz = Math.sin(angle) * 0.35D;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                        pos.x + Math.cos(angle) * 1.5D,
                        pos.y + 0.2D,
                        pos.z + Math.sin(angle) * 1.5D,
                        vx, 0.04D, vz);
            }
            Vec3 eyePos = pos.add(msg.direction);
            for (double y = eyePos.y; y < eyePos.y + 25.0D; y += 1.5D) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                        eyePos.x + (rand.nextDouble() - 0.5D) * 0.4D,
                        y,
                        eyePos.z + (rand.nextDouble() - 0.5D) * 0.4D,
                        0.0D, 0.04D, 0.0D);
            }
        } else if ("amaterasu_burst".equals(path)) {
            Vec3 eyePos = pos.add(msg.direction);
            for (int i = 0; i < 16; i++) {
                level.addParticle(ParticleTypes.SQUID_INK,
                        pos.x + (rand.nextDouble() - 0.5D) * 0.8D,
                        pos.y + 0.6D + (rand.nextDouble() - 0.5D) * 0.8D,
                        pos.z + (rand.nextDouble() - 0.5D) * 0.8D,
                        0.0D, 0.08D, 0.0D);
            }
            double dist = Math.min(48.0D, eyePos.distanceTo(pos));
            if (dist > 0.1D) {
                Vec3 beamDir = pos.subtract(eyePos).normalize();
                for (double d = 0.0D; d < dist; d += 0.8D) {
                    Vec3 point = eyePos.add(beamDir.scale(d));
                    level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y, point.z, 0.0D, 0.01D, 0.0D);
                    level.addParticle(ParticleTypes.SMOKE, point.x, point.y, point.z, 0.0D, 0.01D, 0.0D);
                }
            }
        } else if ("hakke_kaiten_dome".equals(path)) {
            for (int ring = 0; ring < 3; ring++) {
                double yOff = 0.3D + ring * 0.85D;
                double r = rawScale * (ring == 1 ? 0.95D : 0.72D);
                for (int i = 0; i < 24; i++) {
                    double angle = (2.0D * Math.PI * i) / 24.0D;
                    double px = pos.x + Math.cos(angle) * r;
                    double pz = pos.z + Math.sin(angle) * r;
                    level.addParticle(ParticleTypes.END_ROD, px, pos.y + yOff, pz, 0.0D, 0.02D, 0.0D);
                }
            }
        } else if ("rasenshuriken_vortex_dome".equals(path)) {
            int vt = msg.colorHex;
            for (int i = 0; i < 6; i++) {
                double angle = (vt * 0.45D) + (i * Math.PI / 3.0D);
                double r = 1.5D + (i % 3) * 1.4D;
                double px = pos.x + Math.cos(angle) * r;
                double pz = pos.z + Math.sin(angle) * r;
                double py = pos.y + (rand.nextDouble() - 0.3D) * 2.5D;
                level.addParticle(ParticleTypes.SWEEP_ATTACK, px, py, pz, 0.0D, 0.0D, 0.0D);
                level.addParticle(ParticleTypes.CLOUD, px, py, pz, 0.0D, 0.02D, 0.0D);
            }
        } else if ("dodge_dash".equals(path)) {
            for (int i = 0; i < 10; i++) {
                level.addParticle(ParticleTypes.CLOUD,
                        pos.x + (rand.nextDouble() - 0.5D) * 0.5D,
                        pos.y + rand.nextDouble() * 0.6D,
                        pos.z + (rand.nextDouble() - 0.5D) * 0.5D,
                        -dir.x * 0.25D, 0.03D, -dir.z * 0.25D);
            }
            for (int i = 0; i < 4; i++) {
                level.addParticle(ParticleTypes.POOF,
                        pos.x + (rand.nextDouble() - 0.5D) * 0.4D,
                        pos.y + 0.1D,
                        pos.z + (rand.nextDouble() - 0.5D) * 0.4D,
                        -dir.x * 0.15D, 0.02D, -dir.z * 0.15D);
            }
        } else if ("steam_clash".equals(path)) {
            for (int i = 0; i < 28; i++) {
                double vx = (rand.nextDouble() - 0.5D) * 0.32D;
                double vy = 0.06D + rand.nextDouble() * 0.16D;
                double vz = (rand.nextDouble() - 0.5D) * 0.32D;
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y + 0.2D, pos.z, vx, vy, vz);
            }
            for (int i = 0; i < 16; i++) {
                double vx = (rand.nextDouble() - 0.5D) * 0.25D;
                double vy = (rand.nextDouble() - 0.2D) * 0.18D;
                double vz = (rand.nextDouble() - 0.5D) * 0.25D;
                level.addParticle(ParticleTypes.CLOUD, pos.x, pos.y + 0.2D, pos.z, vx, vy, vz);
            }
        } else if ("chakra_activation".equals(path)) {
            DustParticleOptions chakraDust = new DustParticleOptions(ARGB.opaque(msg.colorHex), 1.15F);
            for (int i = 0; i < 14; i++) {
                double angle = (2.0D * Math.PI * i) / 14.0D;
                double px = pos.x + Math.cos(angle) * 0.75D;
                double pz = pos.z + Math.sin(angle) * 0.75D;
                level.addParticle(chakraDust, px, pos.y + 0.25D + (i % 3) * 0.45D, pz, 0.0D, 0.06D, 0.0D);
            }
        } else {
            DustParticleOptions coloredDust = new DustParticleOptions(ARGB.opaque(msg.colorHex), Math.min(2.5f, scale));
            for (int i = 0; i < 18; i++) {
                level.addParticle(coloredDust,
                        pos.x + (rand.nextDouble() - 0.5) * scale,
                        pos.y + (rand.nextDouble() - 0.5) * scale,
                        pos.z + (rand.nextDouble() - 0.5) * scale,
                        dir.x * 0.2, dir.y * 0.2, dir.z * 0.2);
            }
        }
    }
}
