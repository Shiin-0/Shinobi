package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.client.model.entity.ArmoredSusanooModel;
import com.hamzazengin.shinobi.client.model.entity.SusanooRibcageModel;
import com.hamzazengin.shinobi.client.model.entity.ToadSageBossModel;
import com.hamzazengin.shinobi.client.model.item.model.AnbuMaskModel;
import com.hamzazengin.shinobi.client.model.item.model.HeadbandModel;
import com.hamzazengin.shinobi.client.model.item.model.KageHatModel;
import com.hamzazengin.shinobi.client.model.item.model.ShinobiArmorModel;
import com.hamzazengin.shinobi.client.model.jutsu.BoneShrapnelModel;
import com.hamzazengin.shinobi.client.model.jutsu.ChakraTransferModel;
import com.hamzazengin.shinobi.client.model.jutsu.DeepForestModel;
import com.hamzazengin.shinobi.client.model.jutsu.HakkeKaitenModel;
import com.hamzazengin.shinobi.client.model.jutsu.HiraishinSlashModel;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels;
import com.hamzazengin.shinobi.client.model.jutsu.ShadowStrangleModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShinraTenseiModel;
import com.hamzazengin.shinobi.client.model.jutsu.SusanooSlashModel;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.BoneShrapnelRenderer;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Stream;

/**
 * Audit test preventing crashes such as NoSuchElementException from getChild calls on model parts
 * by reflectively baking LayerDefinitions and instantiating every compiled Model subclass.
 */
public class ModelPartsAuditTest {

    private static final String MODEL_PACKAGE = "com.hamzazengin.shinobi.client.model";
    private static final String MODEL_PACKAGE_PATH = MODEL_PACKAGE.replace('.', '/');

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void testAllCompiledModelClassesBakeAndInstantiateCleanly() throws Exception {
        List<Class<?>> modelClasses = discoverCompiledModelClasses();
        Assertions.assertFalse(modelClasses.isEmpty(),
                "Expected to discover compiled Model subclasses under " + MODEL_PACKAGE);

        List<String> errors = new ArrayList<>();
        int verifiedLayers = 0;

        for (Class<?> cls : modelClasses) {
            if (Modifier.isAbstract(cls.getModifiers())) {
                continue;
            }
            if (!Model.class.isAssignableFrom(cls)) {
                continue;
            }

            Constructor<?> ctor;
            try {
                ctor = cls.getConstructor(ModelPart.class);
            } catch (NoSuchMethodException e) {
                errors.add(cls.getName() + " does not expose a public constructor(ModelPart)");
                continue;
            }

            List<Method> layerFactories = new ArrayList<>();
            for (Method method : cls.getDeclaredMethods()) {
                if (Modifier.isStatic(method.getModifiers())
                        && Modifier.isPublic(method.getModifiers())
                        && LayerDefinition.class.isAssignableFrom(method.getReturnType())) {
                    layerFactories.add(method);
                }
            }

            if (layerFactories.isEmpty()) {
                errors.add(cls.getName() + " has no public static LayerDefinition factory method");
                continue;
            }

            for (Method factory : layerFactories) {
                Class<?>[] params = factory.getParameterTypes();
                if (params.length == 0) {
                    verifiedLayers++;
                    verifyFactoryInvocation(cls, ctor, factory, new Object[0], errors);
                } else if (params.length == 1 && params[0] == boolean.class) {
                    verifiedLayers += 2;
                    verifyFactoryInvocation(cls, ctor, factory, new Object[]{Boolean.TRUE}, errors);
                    verifyFactoryInvocation(cls, ctor, factory, new Object[]{Boolean.FALSE}, errors);
                }
            }
        }

        Assertions.assertTrue(verifiedLayers >= 30,
                "Expected at least 30 verified model layers via reflection, got " + verifiedLayers);
        Assertions.assertTrue(errors.isEmpty(),
                "Found " + errors.size() + " model part/layer errors:\n" + String.join("\n", errors));
    }

    private static void verifyFactoryInvocation(Class<?> cls,
                                                Constructor<?> ctor,
                                                Method factory,
                                                Object[] args,
                                                List<String> errors) {
        String label = cls.getSimpleName() + "." + factory.getName()
                + (args.length == 0 ? "()" : "(" + args[0] + ")");
        try {
            LayerDefinition layerDef = (LayerDefinition) factory.invoke(null, args);
            if (layerDef == null) {
                errors.add(label + " returned null LayerDefinition");
                return;
            }
            ModelPart root = layerDef.bakeRoot();
            Object instance = ctor.newInstance(root);
            if (instance == null) {
                errors.add(label + " failed to instantiate model");
                return;
            }
            if (HumanoidModel.class.isAssignableFrom(cls)) {
                ModelPart head = root.getChild("head");
                head.getChild("hat");
                root.getChild("body");
                root.getChild("right_arm");
                root.getChild("left_arm");
                root.getChild("right_leg");
                root.getChild("left_leg");
            }
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            errors.add(label + " threw " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
        }
    }

    private static List<Class<?>> discoverCompiledModelClasses() throws IOException, ClassNotFoundException {
        List<Class<?>> classes = new ArrayList<>();
        ClassLoader loader = ModelPartsAuditTest.class.getClassLoader();
        Enumeration<URL> resources = loader.getResources(MODEL_PACKAGE_PATH);
        while (resources.hasMoreElements()) {
            URL url = resources.nextElement();
            if (!"file".equals(url.getProtocol())) {
                continue;
            }
            Path rootPath = Paths.get(URI.create(url.toString()));
            scanCompiledModelDirectory(rootPath, classes);
        }
        if (classes.isEmpty()) {
            Path fallbackRoot = Paths.get("build/classes/java/main").resolve(MODEL_PACKAGE_PATH);
            scanCompiledModelDirectory(fallbackRoot, classes);
        }
        return classes;
    }

    private static void scanCompiledModelDirectory(Path rootPath, List<Class<?>> classes)
            throws IOException, ClassNotFoundException {
        if (!Files.isDirectory(rootPath)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(rootPath)) {
            List<Path> classFiles = stream.filter(p -> p.toString().endsWith(".class")).toList();
            for (Path classFile : classFiles) {
                String relative = rootPath.relativize(classFile).toString();
                String className = MODEL_PACKAGE + "." + relative
                        .substring(0, relative.length() - ".class".length())
                        .replace('/', '.')
                        .replace('\\', '.');
                classes.add(Class.forName(className));
            }
        }
    }

    @Test
    public void testHumanoidModelsBakeAndContainHeadHatHierarchy() {
        assertHumanoidModel(new SusanooRibcageModel(SusanooRibcageModel.createLayer().bakeRoot()),
                SusanooRibcageModel.createLayer().bakeRoot(), "SusanooRibcageModel");
        assertHumanoidModel(new ArmoredSusanooModel(ArmoredSusanooModel.createBodyLayer().bakeRoot()),
                ArmoredSusanooModel.createBodyLayer().bakeRoot(), "ArmoredSusanooModel");
        assertHumanoidModel(new AnbuMaskModel(AnbuMaskModel.createLayer(true).bakeRoot()),
                AnbuMaskModel.createLayer(true).bakeRoot(), "AnbuMaskModel(ears)");
        assertHumanoidModel(new AnbuMaskModel(AnbuMaskModel.createLayer(false).bakeRoot()),
                AnbuMaskModel.createLayer(false).bakeRoot(), "AnbuMaskModel(noEars)");
        assertHumanoidModel(new HeadbandModel(HeadbandModel.createLayer().bakeRoot()),
                HeadbandModel.createLayer().bakeRoot(), "HeadbandModel");
        assertHumanoidModel(new KageHatModel(KageHatModel.createLayer().bakeRoot()),
                KageHatModel.createLayer().bakeRoot(), "KageHatModel");
        assertHumanoidModel(new ShinobiArmorModel(ShinobiArmorModel.createChuninVestLayer().bakeRoot()),
                ShinobiArmorModel.createChuninVestLayer().bakeRoot(), "ShinobiArmorModel(chuninVest)");
        assertHumanoidModel(new ShinobiArmorModel(ShinobiArmorModel.createJoninVestLayer().bakeRoot()),
                ShinobiArmorModel.createJoninVestLayer().bakeRoot(), "ShinobiArmorModel(joninVest)");
        assertHumanoidModel(new ShinobiArmorModel(ShinobiArmorModel.createAnbuArmorLayer().bakeRoot()),
                ShinobiArmorModel.createAnbuArmorLayer().bakeRoot(), "ShinobiArmorModel(anbuArmor)");
        assertHumanoidModel(new ShinobiArmorModel(ShinobiArmorModel.createAkatsukiCloakLayer().bakeRoot()),
                ShinobiArmorModel.createAkatsukiCloakLayer().bakeRoot(), "ShinobiArmorModel(akatsukiCloak)");
        assertHumanoidModel(new ShinobiArmorModel(ShinobiArmorModel.createSageCloakLayer().bakeRoot()),
                ShinobiArmorModel.createSageCloakLayer().bakeRoot(), "ShinobiArmorModel(sageCloak)");
        assertHumanoidModel(new ShinobiArmorModel(ShinobiArmorModel.createWarringStatesArmorLayer().bakeRoot()),
                ShinobiArmorModel.createWarringStatesArmorLayer().bakeRoot(), "ShinobiArmorModel(warringStatesArmor)");

        assertLegArmorModel(ShinobiArmorModel.createShinobiLeggingsLayer().bakeRoot(), "ShinobiArmorModel(shinobiLeggings)");
        assertLegArmorModel(ShinobiArmorModel.createShinobiSandalsLayer().bakeRoot(), "ShinobiArmorModel(shinobiSandals)");
        assertLegArmorModel(ShinobiArmorModel.createAnbuLeggingsLayer().bakeRoot(), "ShinobiArmorModel(anbuLeggings)");
        assertLegArmorModel(ShinobiArmorModel.createAnbuBootsLayer().bakeRoot(), "ShinobiArmorModel(anbuBoots)");
        assertLegArmorModel(ShinobiArmorModel.createWarringStatesLeggingsLayer().bakeRoot(), "ShinobiArmorModel(warringStatesLeggings)");
        assertLegArmorModel(ShinobiArmorModel.createWarringStatesBootsLayer().bakeRoot(), "ShinobiArmorModel(warringStatesBoots)");

        ModelPart toadRoot = ToadSageBossModel.createBodyLayer().bakeRoot();
        Assertions.assertNotNull(new ToadSageBossModel(toadRoot),
                "ToadSageBossModel should instantiate cleanly");

        ModelPart chainsRoot = JutsuVisualModels.AdamantineChainsModel.createLayer().bakeRoot();
        Assertions.assertNotNull(new JutsuVisualModels.AdamantineChainsModel(chainsRoot),
                "AdamantineChainsModel should instantiate cleanly");
        Assertions.assertNotNull(chainsRoot.getChild("seal_ring"));
        Assertions.assertNotNull(chainsRoot.getChild("inner_seal_ring"));
        Assertions.assertNotNull(chainsRoot.getChild("chains_group"));

        ModelPart ashRoot = JutsuVisualModels.AshCloudModel.createLayer().bakeRoot();
        Assertions.assertNotNull(new JutsuVisualModels.AshCloudModel(ashRoot),
                "AshCloudModel should instantiate cleanly");
        Assertions.assertNotNull(ashRoot.getChild("core_plume"));
        Assertions.assertNotNull(ashRoot.getChild("swirl_ring"));
        Assertions.assertNotNull(ashRoot.getChild("ember_crown"));

        ModelPart waterWallRoot = JutsuVisualModels.WaterWallModel.createLayer().bakeRoot();
        Assertions.assertNotNull(new JutsuVisualModels.WaterWallModel(waterWallRoot),
                "WaterWallModel should instantiate cleanly");
        Assertions.assertNotNull(waterWallRoot.getChild("wave_base"));
        Assertions.assertNotNull(waterWallRoot.getChild("crest_surge"));
        Assertions.assertNotNull(waterWallRoot.getChild("foam_rings"));

        ModelPart scalpelRoot = JutsuVisualModels.ChakraScalpelModel.createLayer().bakeRoot();
        Assertions.assertNotNull(new JutsuVisualModels.ChakraScalpelModel(scalpelRoot),
                "ChakraScalpelModel should instantiate cleanly");
        Assertions.assertNotNull(scalpelRoot.getChild("scalpel_core"));
        Assertions.assertNotNull(scalpelRoot.getChild("edge_aura"));
    }

    @Test
    public void testVisualOverhaulModelsAnimateAndNewEntitiesAreRegistered() {
        JutsuVisualModels.VisualState visualState = new JutsuVisualModels.VisualState(12.0F, 0.45F);

        HakkeKaitenModel hakke = new HakkeKaitenModel(HakkeKaitenModel.createLayer().bakeRoot());
        ShadowStrangleModel strangle = new ShadowStrangleModel(ShadowStrangleModel.createLayer().bakeRoot());
        DeepForestModel deepForest = new DeepForestModel(DeepForestModel.createLayer().bakeRoot());
        ChakraTransferModel chakraTransfer = new ChakraTransferModel(ChakraTransferModel.createLayer().bakeRoot());
        HiraishinSlashModel hiraishin = new HiraishinSlashModel(HiraishinSlashModel.createLayer().bakeRoot());
        ShinraTenseiModel shinra = new ShinraTenseiModel(ShinraTenseiModel.createLayer().bakeRoot());
        SusanooSlashModel susanooSlash = new SusanooSlashModel(SusanooSlashModel.createLayer().bakeRoot());

        Assertions.assertDoesNotThrow(() -> hakke.setupAnim(visualState));
        Assertions.assertDoesNotThrow(() -> strangle.setupAnim(visualState));
        Assertions.assertDoesNotThrow(() -> deepForest.setupAnim(visualState));
        Assertions.assertDoesNotThrow(() -> chakraTransfer.setupAnim(visualState));
        Assertions.assertDoesNotThrow(() -> hiraishin.setupAnim(visualState));
        Assertions.assertDoesNotThrow(() -> shinra.setupAnim(visualState));
        Assertions.assertDoesNotThrow(() -> susanooSlash.setupAnim(visualState));

        BoneShrapnelModel boneShrapnel = new BoneShrapnelModel(BoneShrapnelModel.createLayer().bakeRoot());
        BoneShrapnelRenderer.BoneShrapnelRenderState boneState = new BoneShrapnelRenderer.BoneShrapnelRenderState();
        boneState.age = 10.0F;
        boneState.progress = 0.25F;
        Assertions.assertDoesNotThrow(() -> boneShrapnel.setupAnim(boneState));

        ArmoredSusanooModel armoredSusanoo = new ArmoredSusanooModel(ArmoredSusanooModel.createBodyLayer().bakeRoot());
        HumanoidRenderState humanState = new HumanoidRenderState();
        humanState.ageInTicks = 20.0F;
        Assertions.assertDoesNotThrow(() -> armoredSusanoo.setupAnim(humanState));

        Assertions.assertEquals(14, JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN);
        Assertions.assertEquals(15, JutsuVisualEffectEntity.TYPE_SHADOW_STRANGLE);
        Assertions.assertEquals(16, JutsuVisualEffectEntity.TYPE_DEEP_FOREST);
        Assertions.assertEquals(17, JutsuVisualEffectEntity.TYPE_CHAKRA_TRANSFER);
        Assertions.assertEquals(18, JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH);
        Assertions.assertEquals(19, JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI);
        Assertions.assertEquals(20, JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH);
        Assertions.assertEquals("bone_shrapnel", ShinobiEntities.BONE_SHRAPNEL.getId().getPath());
    }

    @Test
    public void testHeadbandArmorTextureUvBounds() throws Exception {
        ModelPart root = HeadbandModel.createLayer().bakeRoot();
        ModelPart metalPlate = root.getChild("head").getChild("metal_plate");
        Assertions.assertNotNull(metalPlate, "HeadbandModel must define head.metal_plate");

        Path headbandDir = Paths.get("src/main/resources/assets/shinobi/textures/models/armor/headband");
        Assertions.assertTrue(Files.isDirectory(headbandDir), "Headband armor texture directory must exist");
        List<Path> textures;
        try (var stream = Files.list(headbandDir)) {
            textures = stream.filter(p -> p.toString().endsWith(".png")).sorted().toList();
        }
        Assertions.assertEquals(24, textures.size(), "Expected 24 headband armor textures");
        for (Path texPath : textures) {
            var img = javax.imageio.ImageIO.read(texPath.toFile());
            Assertions.assertNotNull(img, "Failed to read " + texPath.getFileName());
            Assertions.assertEquals(512, img.getWidth(), texPath.getFileName() + " width must be 512");
            Assertions.assertEquals(256, img.getHeight(), texPath.getFileName() + " height must be 256");
        }
    }

    private static void assertHumanoidModel(Object instance, ModelPart root, String label) {
        Assertions.assertNotNull(instance, label + " should instantiate cleanly");
        ModelPart head = root.getChild("head");
        Assertions.assertNotNull(head, label + " missing 'head' child");
        ModelPart hat = head.getChild("hat");
        Assertions.assertNotNull(hat, label + " missing 'hat' child under 'head'");
    }

    private static void assertLegArmorModel(ModelPart root, String label) {
        assertHumanoidModel(new ShinobiArmorModel(root), root, label);
        Assertions.assertNotNull(root.getChild("right_leg"), label + " missing 'right_leg' child");
        Assertions.assertNotNull(root.getChild("left_leg"), label + " missing 'left_leg' child");
    }
}
