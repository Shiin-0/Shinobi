package com.hamzazengin.shinobi.client.renderer;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.item.model.AnbuMaskModel;
import com.hamzazengin.shinobi.client.model.item.model.HeadbandModel;
import com.hamzazengin.shinobi.client.model.item.model.KageHatModel;
import com.hamzazengin.shinobi.client.model.item.model.ShinobiArmorModel;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorItem;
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
 * and 24 retained headband models, binds them to their corresponding {@link ShinobiArmorItem}s,
 * and resets first-person model caches.
 */
public class ShinobiRenderer implements ResourceManagerReloadListener {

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
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.CHUNIN_VEST_LAYER));
        HumanoidModel<HumanoidRenderState> anbuArmorModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.ANBU_ARMOR_LAYER));
        HumanoidModel<HumanoidRenderState> akatsukiCloakModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.AKATSUKI_CLOAK_LAYER));
        HumanoidModel<HumanoidRenderState> joninVestModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.JONIN_VEST_LAYER));
        HumanoidModel<HumanoidRenderState> sageCloakModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.SAGE_CLOAK_LAYER));
        HumanoidModel<HumanoidRenderState> warringStatesArmorModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.WARRING_STATES_ARMOR_LAYER));

        HumanoidModel<HumanoidRenderState> shinobiLeggingsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.SHINOBI_LEGGINGS_LAYER));
        HumanoidModel<HumanoidRenderState> shinobiSandalsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.SHINOBI_SANDALS_LAYER));
        HumanoidModel<HumanoidRenderState> anbuLeggingsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.ANBU_LEGGINGS_LAYER));
        HumanoidModel<HumanoidRenderState> anbuBootsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.ANBU_BOOTS_LAYER));
        HumanoidModel<HumanoidRenderState> warringStatesLeggingsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.WARRING_STATES_LEGGINGS_LAYER));
        HumanoidModel<HumanoidRenderState> warringStatesBootsModel =
                new ShinobiArmorModel(modelSet.bakeLayer(ShinobiRenderEvents.WARRING_STATES_BOOTS_LAYER));

        HumanoidModel<HumanoidRenderState> kageHatModel =
                new KageHatModel(modelSet.bakeLayer(ShinobiRenderEvents.KAGE_HAT_LAYER));
        HumanoidModel<HumanoidRenderState> anbuMaskWithEars =
                new AnbuMaskModel(modelSet.bakeLayer(ShinobiRenderEvents.ANBU_MASK_LAYER));
        HumanoidModel<HumanoidRenderState> anbuMaskWithoutEars =
                new AnbuMaskModel(modelSet.bakeLayer(ShinobiRenderEvents.ANBU_MASK_WITHOUT_EARS_LAYER));
        HumanoidModel<HumanoidRenderState> headbandModel =
                new HeadbandModel(modelSet.bakeLayer(ShinobiRenderEvents.HEADBAND_LAYER));

        // Chest Armor (10)
        bindArmor(chuninVestModel, ShinobiItems.CHUNIN_VEST, "textures/models/armor/chunin_vest.png");
        bindArmor(anbuArmorModel, ShinobiItems.ANBU_ARMOR, "textures/models/armor/anbu_armor.png");
        bindArmor(akatsukiCloakModel, ShinobiItems.AKATSUKI_CLOAK, "textures/models/armor/akatsuki_cloak.png");
        bindArmor(akatsukiCloakModel, ShinobiItems.AKATSUKI_LEADER_CLOAK, "textures/models/armor/akatsuki_leader_cloak.png");
        bindArmor(joninVestModel, ShinobiItems.JONIN_VEST, "textures/models/armor/jonin_vest.png");
        bindArmor(joninVestModel, ShinobiItems.SAND_JONIN_VEST, "textures/models/armor/sand_jonin_vest.png");
        bindArmor(joninVestModel, ShinobiItems.MIST_JONIN_VEST, "textures/models/armor/mist_jonin_vest.png");
        bindArmor(joninVestModel, ShinobiItems.CLOUD_JONIN_VEST, "textures/models/armor/cloud_jonin_vest.png");
        bindArmor(joninVestModel, ShinobiItems.ROCK_JONIN_VEST, "textures/models/armor/rock_jonin_vest.png");
        bindArmor(sageCloakModel, ShinobiItems.SAGE_CLOAK, "textures/models/armor/sage_cloak.png");
        bindArmor(warringStatesArmorModel, ShinobiItems.WARRING_STATES_ARMOR, "textures/models/armor/warring_states_armor.png");

        // Leggings & Boots (6)
        bindArmor(shinobiLeggingsModel, ShinobiItems.SHINOBI_LEGGINGS, "textures/models/armor/shinobi_leggings.png");
        bindArmor(shinobiSandalsModel, ShinobiItems.SHINOBI_SANDALS, "textures/models/armor/shinobi_sandals.png");
        bindArmor(anbuLeggingsModel, ShinobiItems.ANBU_LEGGINGS, "textures/models/armor/anbu_leggings.png");
        bindArmor(anbuBootsModel, ShinobiItems.ANBU_BOOTS, "textures/models/armor/anbu_boots.png");
        bindArmor(warringStatesLeggingsModel, ShinobiItems.WARRING_STATES_LEGGINGS, "textures/models/armor/warring_states_leggings.png");
        bindArmor(warringStatesBootsModel, ShinobiItems.WARRING_STATES_BOOTS, "textures/models/armor/warring_states_boots.png");

        // Kage Hats (5)
        bindArmor(kageHatModel, ShinobiItems.KAGE_HAT, "textures/models/armor/kage_hat.png");
        bindArmor(kageHatModel, ShinobiItems.KAZEKAGE_HAT, "textures/models/armor/kazekage_hat.png");
        bindArmor(kageHatModel, ShinobiItems.MIZUKAGE_HAT, "textures/models/armor/mizukage_hat.png");
        bindArmor(kageHatModel, ShinobiItems.RAIKAGE_HAT, "textures/models/armor/raikage_hat.png");
        bindArmor(kageHatModel, ShinobiItems.TSUCHIKAGE_HAT, "textures/models/armor/tsuchikage_hat.png");

        // ANBU Masks (5: Red/Blue with ears; Green/Mist/Yellow without ears)
        bindArmor(anbuMaskWithEars, ShinobiItems.RED_ANBU_MASK, "textures/models/armor/red_anbu_mask.png");
        bindArmor(anbuMaskWithEars, ShinobiItems.BLUE_ANBU_MASK, "textures/models/armor/blue_anbu_mask.png");
        bindArmor(anbuMaskWithoutEars, ShinobiItems.GREEN_ANBU_MASK, "textures/models/armor/green_anbu_mask.png");
        bindArmor(anbuMaskWithoutEars, ShinobiItems.MIST_ANBU_MASK, "textures/models/armor/mist_anbu_mask.png");
        bindArmor(anbuMaskWithoutEars, ShinobiItems.YELLOW_ANBU_MASK, "textures/models/armor/yellow_anbu_mask.png");

        // Retained Village Headbands (24)
        bindArmor(headbandModel, ShinobiItems.HEADBAND_BLUE, "textures/models/armor/headband/headband_blue_blank.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_BLACK, "textures/models/armor/headband/headband_black_blank.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_RED, "textures/models/armor/headband/headband_red_blank.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_LEAF, "textures/models/armor/headband/headband_leafvillage.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_LEAF_SCRATCHED, "textures/models/armor/headband/headband_leafvillage_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_LEAF_BLACK, "textures/models/armor/headband/headband_leafvillage_black.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_LEAF_BLACK_SCRATCHED, "textures/models/armor/headband/headband_leafvillage_black_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_ROCK, "textures/models/armor/headband/headband_rock.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_ROCK_SCRATCHED, "textures/models/armor/headband/headband_rock_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_SAND, "textures/models/armor/headband/headband_sandblack.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_SAND_SCRATCHED, "textures/models/armor/headband/headband_sandblack_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_SOUND, "textures/models/armor/headband/headband_soundvillage.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_SOUND_SCRATCHED, "textures/models/armor/headband/headband_soundvillage_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_MIST, "textures/models/armor/headband/headband_mistblack.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_MIST_SCRATCHED, "textures/models/armor/headband/headband_mistblack_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_WATERFALL, "textures/models/armor/headband/headband_waterfallblack.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_WATERFALL_SCRATCHED, "textures/models/armor/headband/headband_waterfallblack_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_CLOUD, "textures/models/armor/headband/headband_cloudblack.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_CLOUD_SCRATCHED, "textures/models/armor/headband/headband_cloudblack_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_RAIN, "textures/models/armor/headband/headband_rainblack.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_RAIN_SCRATCHED, "textures/models/armor/headband/headband_rainblack_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_GRASS, "textures/models/armor/headband/headband_grassblack.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_GRASS_SCRATCHED, "textures/models/armor/headband/headband_grassblack_scratched.png");
        bindArmor(headbandModel, ShinobiItems.HEADBAND_LAVA, "textures/models/armor/headband/headband_lavavillage.png");

        FirstPersonJutsuRenderer.resetModels();
        FirstPersonWorldRenderer.resetModels();
    }

    private static void bindArmor(HumanoidModel<HumanoidRenderState> model, DeferredItem<Item> itemHolder, String texturePath) {
        if (itemHolder.get() instanceof ShinobiArmorItem armorItem) {
            armorItem.setArmorModel(model);
            armorItem.setArmorTexture(texturePath);
        }
    }
}
