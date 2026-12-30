package com.hamzazengin.shinobi.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * Shared smooth procedural 3D mesh helper for Shinobi v1.5+ visual effects and boss ornaments.
 * Provides shader-friendly UV spheres, torus rings (outward unit vertex normals, valid lightmap,
 * {@link OverlayTexture#NO_OVERLAY}), and near-camera alpha fading to prevent screen-blocking glare.
 */
public final class SmoothMeshHelper {

    public static final double DEFAULT_NEAR_FADE_START = 1.25D;
    public static final double DEFAULT_NEAR_CUTOFF = 0.65D;

    private SmoothMeshHelper() {
    }

    /**
     * Smoothly fades alpha from 1.0 at {@code fadeStart} down to 0.0 at {@code cutoff}.
     */
    public static float computeNearCameraAlpha(double distance, double fadeStart, double cutoff) {
        if (Double.isNaN(distance) || distance <= cutoff) {
            return 0.0F;
        }
        if (distance >= fadeStart || fadeStart <= cutoff) {
            return 1.0F;
        }
        return (float) Mth.clamp((distance - cutoff) / (fadeStart - cutoff), 0.0D, 1.0D);
    }

    public static float computeNearCameraAlpha(double distance) {
        return computeNearCameraAlpha(distance, DEFAULT_NEAR_FADE_START, DEFAULT_NEAR_CUTOFF);
    }

    /**
     * Computes the outward-facing unit normal for a point on a sphere centered at origin.
     */
    public static float[] sphereUnitNormal(float nx, float ny, float nz) {
        float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0E-6F) {
            return new float[]{0.0F, 1.0F, 0.0F};
        }
        return new float[]{nx / len, ny / len, nz / len};
    }

    /**
     * Renders a smooth UV-sphere centered at the current pose origin with outward unit normals.
     * Uses quads compatible with vanilla and Iris/Complementary translucent/solid entity render types.
     */
    public static void renderSphere(PoseStack.Pose pose, VertexConsumer vc,
                                    float radius, int slices, int stacks,
                                    int light, float r, float g, float b, float a) {
        if (a <= 0.005F || radius <= 0.0F || slices < 3 || stacks < 2) {
            return;
        }
        int overlay = OverlayTexture.NO_OVERLAY;
        for (int stack = 0; stack < stacks; stack++) {
            float v0 = (float) stack / (float) stacks;
            float v1 = (float) (stack + 1) / (float) stacks;
            float phi0 = (float) (Math.PI * v0 - Math.PI * 0.5D);
            float phi1 = (float) (Math.PI * v1 - Math.PI * 0.5D);
            float y0 = Mth.sin(phi0);
            float c0 = Mth.cos(phi0);
            float y1 = Mth.sin(phi1);
            float c1 = Mth.cos(phi1);

            for (int slice = 0; slice < slices; slice++) {
                float u0 = (float) slice / (float) slices;
                float u1 = (float) (slice + 1) / (float) slices;
                float theta0 = (float) (Math.PI * 2.0D * u0);
                float theta1 = (float) (Math.PI * 2.0D * u1);

                float x00 = c0 * Mth.cos(theta0);
                float z00 = c0 * Mth.sin(theta0);
                float x01 = c0 * Mth.cos(theta1);
                float z01 = c0 * Mth.sin(theta1);
                float x10 = c1 * Mth.cos(theta0);
                float z10 = c1 * Mth.sin(theta0);
                float x11 = c1 * Mth.cos(theta1);
                float z11 = c1 * Mth.sin(theta1);

                vc.addVertex(pose, x00 * radius, y0 * radius, z00 * radius)
                        .setColor(r, g, b, a).setUv(u0, v0).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x00, y0, z00);
                vc.addVertex(pose, x01 * radius, y0 * radius, z01 * radius)
                        .setColor(r, g, b, a).setUv(u1, v0).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x01, y0, z01);
                vc.addVertex(pose, x11 * radius, y1 * radius, z11 * radius)
                        .setColor(r, g, b, a).setUv(u1, v1).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x11, y1, z11);
                vc.addVertex(pose, x10 * radius, y1 * radius, z10 * radius)
                        .setColor(r, g, b, a).setUv(u0, v1).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x10, y1, z10);
            }
        }
    }

    /**
     * Renders a smooth UV-sphere with subtle directional sunlit top / shaded bottom vertex tinting
     * while preserving exact Iris NEW_ENTITY vertex order (pos -> color -> uv -> overlay -> light -> normal).
     */
    public static void renderDirectionalSphere(PoseStack.Pose pose, VertexConsumer vc,
                                               float radius, int slices, int stacks,
                                               int light, float r, float g, float b, float a) {
        if (a <= 0.005F || radius <= 0.0F || slices < 3 || stacks < 2) {
            return;
        }
        int overlay = OverlayTexture.NO_OVERLAY;
        for (int stack = 0; stack < stacks; stack++) {
            float v0 = (float) stack / (float) stacks;
            float v1 = (float) (stack + 1) / (float) stacks;
            float phi0 = (float) (Math.PI * v0 - Math.PI * 0.5D);
            float phi1 = (float) (Math.PI * v1 - Math.PI * 0.5D);
            float y0 = Mth.sin(phi0);
            float c0 = Mth.cos(phi0);
            float y1 = Mth.sin(phi1);
            float c1 = Mth.cos(phi1);

            float shade0 = Mth.clamp(0.76F + (y0 * 0.5F + 0.5F) * 0.36F, 0.72F, 1.12F);
            float shade1 = Mth.clamp(0.76F + (y1 * 0.5F + 0.5F) * 0.36F, 0.72F, 1.12F);
            float r0 = Mth.clamp(r * shade0, 0.0F, 1.0F);
            float g0 = Mth.clamp(g * shade0, 0.0F, 1.0F);
            float b0 = Mth.clamp(b * shade0, 0.0F, 1.0F);
            float r1 = Mth.clamp(r * shade1, 0.0F, 1.0F);
            float g1 = Mth.clamp(g * shade1, 0.0F, 1.0F);
            float b1 = Mth.clamp(b * shade1, 0.0F, 1.0F);

            for (int slice = 0; slice < slices; slice++) {
                float u0 = (float) slice / (float) slices;
                float u1 = (float) (slice + 1) / (float) slices;
                float theta0 = (float) (Math.PI * 2.0D * u0);
                float theta1 = (float) (Math.PI * 2.0D * u1);

                float x00 = c0 * Mth.cos(theta0);
                float z00 = c0 * Mth.sin(theta0);
                float x01 = c0 * Mth.cos(theta1);
                float z01 = c0 * Mth.sin(theta1);
                float x10 = c1 * Mth.cos(theta0);
                float z10 = c1 * Mth.sin(theta0);
                float x11 = c1 * Mth.cos(theta1);
                float z11 = c1 * Mth.sin(theta1);

                vc.addVertex(pose, x00 * radius, y0 * radius, z00 * radius)
                        .setColor(r0, g0, b0, a).setUv(u0, v0).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x00, y0, z00);
                vc.addVertex(pose, x01 * radius, y0 * radius, z01 * radius)
                        .setColor(r0, g0, b0, a).setUv(u1, v0).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x01, y0, z01);
                vc.addVertex(pose, x11 * radius, y1 * radius, z11 * radius)
                        .setColor(r1, g1, b1, a).setUv(u1, v1).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x11, y1, z11);
                vc.addVertex(pose, x10 * radius, y1 * radius, z10 * radius)
                        .setColor(r1, g1, b1, a).setUv(u0, v1).setOverlay(overlay).setLight(light)
                        .setNormal(pose, x10, y1, z10);
            }
        }
    }

    /**
     * Renders a smooth horizontal torus ring in the XZ plane centered at origin.
     * Ideal for Shinra/Bansho telegraphs and Chibaku orbital rings.
     */
    public static void renderTorusRing(PoseStack.Pose pose, VertexConsumer vc,
                                       float majorRadius, float minorRadius,
                                       int majorSegments, int minorSegments,
                                       int light, float r, float g, float b, float a) {
        if (a <= 0.005F || majorRadius <= 0.0F || minorRadius <= 0.0F || majorSegments < 6 || minorSegments < 4) {
            return;
        }
        int overlay = OverlayTexture.NO_OVERLAY;
        for (int i = 0; i < majorSegments; i++) {
            float u0 = (float) i / (float) majorSegments;
            float u1 = (float) (i + 1) / (float) majorSegments;
            float a0 = (float) (Math.PI * 2.0D * u0);
            float a1 = (float) (Math.PI * 2.0D * u1);
            float ca0 = Mth.cos(a0);
            float sa0 = Mth.sin(a0);
            float ca1 = Mth.cos(a1);
            float sa1 = Mth.sin(a1);

            for (int j = 0; j < minorSegments; j++) {
                float v0 = (float) j / (float) minorSegments;
                float v1 = (float) (j + 1) / (float) minorSegments;
                float b0 = (float) (Math.PI * 2.0D * v0);
                float b1 = (float) (Math.PI * 2.0D * v1);
                float cb0 = Mth.cos(b0);
                float sb0 = Mth.sin(b0);
                float cb1 = Mth.cos(b1);
                float sb1 = Mth.sin(b1);

                addTorusVertex(pose, vc, majorRadius, minorRadius, ca0, sa0, cb0, sb0, u0, v0, overlay, light, r, g, b, a);
                addTorusVertex(pose, vc, majorRadius, minorRadius, ca1, sa1, cb0, sb0, u1, v0, overlay, light, r, g, b, a);
                addTorusVertex(pose, vc, majorRadius, minorRadius, ca1, sa1, cb1, sb1, u1, v1, overlay, light, r, g, b, a);
                addTorusVertex(pose, vc, majorRadius, minorRadius, ca0, sa0, cb1, sb1, u0, v1, overlay, light, r, g, b, a);
            }
        }
    }

    private static void addTorusVertex(PoseStack.Pose pose, VertexConsumer vc,
                                       float majorR, float minorR,
                                       float ca, float sa, float cb, float sb,
                                       float u, float v, int overlay, int light,
                                       float r, float g, float b, float a) {
        float nx = cb * ca;
        float ny = sb;
        float nz = cb * sa;
        float dist = majorR + minorR * cb;
        vc.addVertex(pose, dist * ca, minorR * sb, dist * sa)
                .setColor(r, g, b, a).setUv(u, v).setOverlay(overlay).setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
