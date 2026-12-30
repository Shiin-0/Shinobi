package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.VisualState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Package-private functional contract for modular jutsu visual effect sub-renderers.
 * Dispatched in O(1) by {@link JutsuVisualEffectRenderer} without wrapper allocations.
 */
@FunctionalInterface
interface JutsuEffectSubRenderer {

    void submit(JutsuVisualEffectRenderer.VisualEffectRenderState state,
                PoseStack poseStack,
                SubmitNodeCollector submitNodeCollector,
                RenderType renderType,
                RenderType eyesType,
                VisualState visualState,
                float fadeOut,
                int fullBright,
                int solidLight);
}
