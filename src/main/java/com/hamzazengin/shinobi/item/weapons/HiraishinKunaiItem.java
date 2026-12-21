package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.abilities.jutsus.HiraishinAbility;
import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.entity.projectile.HiraishinKunaiEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Flying Raijin Kunai (Hiraishin Kunai)
 * Marked space-time kunai that serves as a teleportation anchor for Hiraishin no Jutsu.
 */
public class HiraishinKunaiItem extends KunaiItem {

    public HiraishinKunaiItem(Item.Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.RARE));
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        HiraishinKunaiEntity entity = new HiraishinKunaiEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
        entity.setBaseDamage(BASE_PROJECTILE_DAMAGE);
        entity.pickup = AbstractArrow.Pickup.ALLOWED;
        return entity;
    }

    @Override
    public ProjectileItem.DispenseConfig createDispenseConfig() {
        return ProjectileItem.DispenseConfig.builder()
                .positionFunction((source, dir) -> DispenserBlock.getDispensePosition(source, 0.7D, new Vec3(0.0D, 0.1D, 0.0D)))
                .power(2.2F)
                .uncertainty(2.5F)
                .build();
    }

    @Override
    public AbstractArrow createShootingEntity(Level worldIn, Player playerIn) {
        HiraishinKunaiEntity entity = new HiraishinKunaiEntity(worldIn, playerIn);
        entity.pickup = playerIn.getAbilities().instabuild
                ? AbstractArrow.Pickup.CREATIVE_ONLY
                : AbstractArrow.Pickup.ALLOWED;
        if (!worldIn.isClientSide()) {
            int mastery = getOwnerHiraishinMastery(playerIn);
            long durationTicks = HiraishinMarkerTracker.getMarkerDurationTicks(mastery);
            double maxRange = HiraishinMarkerTracker.getMaxTeleportRange(mastery);
            HiraishinMarkerTracker.registerMarker(playerIn, entity, worldIn.getGameTime(), durationTicks);
            if (playerIn instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendOverlayMessage(
                        Component.translatable("item.shinobi.hiraishin_kunai")
                                .append(Component.literal(String.format(Locale.ROOT, " [%ds | %.0fm]", durationTicks / 20L, maxRange)))
                                .withStyle(ChatFormatting.GOLD)
                );
            }
        }
        return entity;
    }

    public static int getOwnerHiraishinMastery(Player player) {
        if (player == null) {
            return 0;
        }
        var ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        return ninjaData != null ? ninjaData.getMastery(HiraishinAbility.HIRAISHIN_ID) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.shinobi.hiraishin_kunai.desc").withStyle(ChatFormatting.GOLD));
    }
}
