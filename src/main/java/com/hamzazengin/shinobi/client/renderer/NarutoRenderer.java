package com.hamzazengin.shinobi.client.renderer;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.item.model.AnbuMaskModel;
import com.hamzazengin.shinobi.client.model.item.model.HeadbandModel;
import com.hamzazengin.shinobi.client.model.item.model.KageHatModel;
import com.hamzazengin.shinobi.client.model.item.model.ShinobiArmorModel;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.item.NarutoItems;
import com.hamzazengin.shinobi.item.armor.NarutoArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Client resource reload listener that bakes all 3D shinobi armor, Kage hat, ANBU mask,
 * and 24 retained headband models, binds them to their corresponding {@link NarutoArmorItem}s,
 * and resets first-person model caches.
 */
public class NarutoRenderer implements ResourceManagerReloadListener {

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        JutsuObjMesh.clearCache();
        com.hamzazengin.shinobi.client.guide.GuideRepository.clearCache();
        EntityModelSet modelSet = Minecraft.getInstance().getEntityModels();
        if (modelSet == null) {
            ShinobiMod.LOGGER.warn("Skipping 3D armor model baking during resource reload: EntityModelSet is null");
            return;
        }

        // Bake 3D chest, leg, boot, hat, mask, and headband models
        HumanoidModel<HumanoidRenderState> chuninVestModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.CHUNIN_VEST_LAYER));
        HumanoidModel<HumanoidRenderState> anbuArmorModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.ANBU_ARMOR_LAYER));
        HumanoidModel<HumanoidRenderState> akatsukiCloakModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.AKATSUKI_CLOAK_LAYER));
        HumanoidModel<HumanoidRenderState> joninVestModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.JONIN_VEST_LAYER));
        HumanoidModel<HumanoidRenderState> sageCloakModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.SAGE_CLOAK_LAYER));
        HumanoidModel<HumanoidRenderState> warringStatesArmorModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.WARRING_STATES_ARMOR_LAYER));

        HumanoidModel<HumanoidRenderState> shinobiLeggingsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.SHINOBI_LEGGINGS_LAYER));
        HumanoidModel<HumanoidRenderState> shinobiSandalsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.SHINOBI_SANDALS_LAYER));
        HumanoidModel<HumanoidRenderState> anbuLeggingsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.ANBU_LEGGINGS_LAYER));
        HumanoidModel<HumanoidRenderState> anbuBootsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.ANBU_BOOTS_LAYER));
        HumanoidModel<HumanoidRenderState> warringStatesLeggingsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.WARRING_STATES_LEGGINGS_LAYER));
        HumanoidModel<HumanoidRenderState> warringStatesBootsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(NarutoRenderEvents.WARRING_STATES_BOOTS_LAYER));

        HumanoidModel<HumanoidRenderState> kageHatModel =
                new KageHatModel(modelSet.bakeLayer(NarutoRenderEvents.KAGE_HAT_LAYER));
        HumanoidModel<HumanoidRenderState> anbuMaskWithEars =
                new AnbuMaskModel(modelSet.bakeLayer(NarutoRenderEvents.ANBU_MASK_LAYER));
        HumanoidModel<HumanoidRenderState> anbuMaskWithoutEars =
                new AnbuMaskModel(modelSet.bakeLayer(NarutoRenderEvents.ANBU_MASK_WITHOUT_EARS_LAYER));
        HumanoidModel<HumanoidRenderState> headbandModel =
                new HeadbandModel(modelSet.bakeLayer(NarutoRenderEvents.HEADBAND_LAYER));

        // Chest Armor (10)
        bindArmor(chuninVestModel, NarutoItems.CHUNIN_VEST, "textures/models/armor/chunin_vest.png");
        bindArmor(anbuArmorModel, NarutoItems.ANBU_ARMOR, "textures/models/armor/anbu_armor.png");
        bindArmor(akatsukiCloakModel, NarutoItems.AKATSUKI_CLOAK, "textures/models/armor/akatsuki_cloak.png");
        bindArmor(joninVestModel, NarutoItems.JONIN_VEST, "textures/models/armor/jonin_vest.png");
        bindArmor(joninVestModel, NarutoItems.SAND_JONIN_VEST, "textures/models/armor/sand_jonin_vest.png");
        bindArmor(joninVestModel, NarutoItems.MIST_JONIN_VEST, "textures/models/armor/mist_jonin_vest.png");
        bindArmor(joninVestModel, NarutoItems.CLOUD_JONIN_VEST, "textures/models/armor/cloud_jonin_vest.png");
        bindArmor(joninVestModel, NarutoItems.ROCK_JONIN_VEST, "textures/models/armor/rock_jonin_vest.png");
        bindArmor(sageCloakModel, NarutoItems.SAGE_CLOAK, "textures/models/armor/sage_cloak.png");
        bindArmor(warringStatesArmorModel, NarutoItems.WARRING_STATES_ARMOR, "textures/models/armor/warring_states_armor.png");

        // Leggings & Boots (6)
        bindArmor(shinobiLeggingsModel, NarutoItems.SHINOBI_LEGGINGS, "textures/models/armor/shinobi_leggings.png");
        bindArmor(shinobiSandalsModel, NarutoItems.SHINOBI_SANDALS, "textures/models/armor/shinobi_sandals.png");
        bindArmor(anbuLeggingsModel, NarutoItems.ANBU_LEGGINGS, "textures/models/armor/anbu_leggings.png");
        bindArmor(anbuBootsModel, NarutoItems.ANBU_BOOTS, "textures/models/armor/anbu_boots.png");
        bindArmor(warringStatesLeggingsModel, NarutoItems.WARRING_STATES_LEGGINGS, "textures/models/armor/warring_states_leggings.png");
        bindArmor(warringStatesBootsModel, NarutoItems.WARRING_STATES_BOOTS, "textures/models/armor/warring_states_boots.png");

        // Kage Hats (5)
        bindArmor(kageHatModel, NarutoItems.KAGE_HAT, "textures/models/armor/kage_hat.png");
        bindArmor(kageHatModel, NarutoItems.KAZEKAGE_HAT, "textures/models/armor/kazekage_hat.png");
        bindArmor(kageHatModel, NarutoItems.MIZUKAGE_HAT, "textures/models/armor/mizukage_hat.png");
        bindArmor(kageHatModel, NarutoItems.RAIKAGE_HAT, "textures/models/armor/raikage_hat.png");
        bindArmor(kageHatModel, NarutoItems.TSUCHIKAGE_HAT, "textures/models/armor/tsuchikage_hat.png");

        // ANBU Masks (5: Red/Blue with ears; Green/Mist/Yellow without ears)
        bindArmor(anbuMaskWithEars, NarutoItems.RED_ANBU_MASK, "textures/models/armor/red_anbu_mask.png");
        bindArmor(anbuMaskWithEars, NarutoItems.BLUE_ANBU_MASK, "textures/models/armor/blue_anbu_mask.png");
        bindArmor(anbuMaskWithoutEars, NarutoItems.GREEN_ANBU_MASK, "textures/models/armor/green_anbu_mask.png");
        bindArmor(anbuMaskWithoutEars, NarutoItems.MIST_ANBU_MASK, "textures/models/armor/mist_anbu_mask.png");
        bindArmor(anbuMaskWithoutEars, NarutoItems.YELLOW_ANBU_MASK, "textures/models/armor/yellow_anbu_mask.png");

        // Retained Village Headbands (24)
        bindArmor(headbandModel, NarutoItems.HEADBAND_BLUE, "textures/models/armor/headband/headband_blue_blank.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_BLACK, "textures/models/armor/headband/headband_black_blank.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_RED, "textures/models/armor/headband/headband_red_blank.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_LEAF, "textures/models/armor/headband/headband_leafvillage.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_LEAF_SCRATCHED, "textures/models/armor/headband/headband_leafvillage_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_LEAF_BLACK, "textures/models/armor/headband/headband_leafvillage_black.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_LEAF_BLACK_SCRATCHED, "textures/models/armor/headband/headband_leafvillage_black_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_ROCK, "textures/models/armor/headband/headband_rock.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_ROCK_SCRATCHED, "textures/models/armor/headband/headband_rock_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_SAND, "textures/models/armor/headband/headband_sandblack.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_SAND_SCRATCHED, "textures/models/armor/headband/headband_sandblack_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_SOUND, "textures/models/armor/headband/headband_soundvillage.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_SOUND_SCRATCHED, "textures/models/armor/headband/headband_soundvillage_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_MIST, "textures/models/armor/headband/headband_mistblack.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_MIST_SCRATCHED, "textures/models/armor/headband/headband_mistblack_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_WATERFALL, "textures/models/armor/headband/headband_waterfallblack.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_WATERFALL_SCRATCHED, "textures/models/armor/headband/headband_waterfallblack_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_CLOUD, "textures/models/armor/headband/headband_cloudblack.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_CLOUD_SCRATCHED, "textures/models/armor/headband/headband_cloudblack_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_RAIN, "textures/models/armor/headband/headband_rainblack.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_RAIN_SCRATCHED, "textures/models/armor/headband/headband_rainblack_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_GRASS, "textures/models/armor/headband/headband_grassblack.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_GRASS_SCRATCHED, "textures/models/armor/headband/headband_grassblack_scratched.png");
        bindArmor(headbandModel, NarutoItems.HEADBAND_LAVA, "textures/models/armor/headband/headband_lavavillage.png");

        FirstPersonJutsuRenderer.resetModels();
        FirstPersonWorldRenderer.resetModels();
    }

    private static void bindArmor(HumanoidModel<HumanoidRenderState> model, DeferredItem<Item> itemHolder, String texturePath) {
        if (itemHolder.get() instanceof NarutoArmorItem armorItem) {
            armorItem.setArmorModel(model);
            armorItem.setArmorTexture(texturePath);
        }
    }
}
