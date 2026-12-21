package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.item.weapons.ExplosiveKunaiItem;
import com.hamzazengin.shinobi.item.weapons.FlashBombItem;
import com.hamzazengin.shinobi.item.weapons.FumaShurikenItem;
import com.hamzazengin.shinobi.item.weapons.HiraishinKunaiItem;
import com.hamzazengin.shinobi.item.weapons.KunaiItem;
import com.hamzazengin.shinobi.item.weapons.SenbonItem;
import com.hamzazengin.shinobi.item.weapons.ShurikenItem;
import com.hamzazengin.shinobi.item.weapons.SmokeBombItem;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that all 8 throwable ninja weapon/bomb items implement {@link ProjectileItem}
 * and that {@link ShinobiMod} wires centralized dispenser registration via {@link FMLCommonSetupEvent}.
 */
public class DispenserThrowablesTest {

    @Test
    void testAllEightThrowablesImplementProjectileItem() {
        List<Class<?>> throwableClasses = List.of(
                KunaiItem.class,
                ExplosiveKunaiItem.class,
                HiraishinKunaiItem.class,
                ShurikenItem.class,
                FumaShurikenItem.class,
                SenbonItem.class,
                SmokeBombItem.class,
                FlashBombItem.class
        );
        for (Class<?> cls : throwableClasses) {
            assertTrue(ProjectileItem.class.isAssignableFrom(cls),
                    cls.getSimpleName() + " must implement ProjectileItem");
        }
    }

    @Test
    void testShinobiModWiresCommonSetupAndDispenserRegistration() throws Exception {
        Method onCommonSetup = ShinobiMod.class.getDeclaredMethod("onCommonSetup", FMLCommonSetupEvent.class);
        assertTrue(Modifier.isPublic(onCommonSetup.getModifiers()));
        assertTrue(Modifier.isStatic(onCommonSetup.getModifiers()));

        Method register = ShinobiMod.class.getDeclaredMethod("registerDispenserBehaviors");
        assertTrue(Modifier.isPublic(register.getModifiers()));
        assertTrue(Modifier.isStatic(register.getModifiers()));

        assertNotNull(DispenserBlock.class.getDeclaredMethod("registerProjectileBehavior", net.minecraft.world.level.ItemLike.class));
    }
}
