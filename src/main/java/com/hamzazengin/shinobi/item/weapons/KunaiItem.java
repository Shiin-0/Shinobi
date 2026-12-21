package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.entity.projectile.KunaiEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Dual-purpose shinobi kunai: provides melee attack modifiers in the main hand
 * and throws a {@link KunaiEntity} projectile on right-click or from a dispenser.
 */
public class KunaiItem extends Item implements ProjectileItem {

    protected static final float THROW_VELOCITY = 3.0F;
    protected static final float THROW_INACCURACY = 1.0F;
    protected static final double BASE_PROJECTILE_DAMAGE = 2.0D;

    public KunaiItem(Item.Properties properties) {
        super(properties.attributes(createAttributes()));
    }

    private static ItemAttributeModifiers createAttributes() {
        return ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 3.0D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, -1.8D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack stack = playerIn.getItemInHand(handIn);
        worldIn.playSound(
                null,
                playerIn.getX(),
                playerIn.getY(),
                playerIn.getZ(),
                SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS,
                1.0F,
                1.0F / (worldIn.getRandom().nextFloat() * 0.4F + 1.2F) + 0.5F
        );

        if (!worldIn.isClientSide()) {
            AbstractArrow projectile = this.createShootingEntity(worldIn, playerIn);
            projectile.shootFromRotation(
                    playerIn,
                    playerIn.getXRot(),
                    playerIn.getYRot(),
                    0.0F,
                    THROW_VELOCITY,
                    THROW_INACCURACY
            );
            projectile.setBaseDamage(BASE_PROJECTILE_DAMAGE);
            projectile.pickup = playerIn.getAbilities().instabuild
                    ? AbstractArrow.Pickup.CREATIVE_ONLY
                    : AbstractArrow.Pickup.ALLOWED;
            worldIn.addFreshEntity(projectile);
        }

        playerIn.awardStat(Stats.ITEM_USED.get(this));
        if (!playerIn.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return InteractionResult.SUCCESS;
    }

    public AbstractArrow createShootingEntity(Level worldIn, Player playerIn) {
        return new KunaiEntity(worldIn, playerIn);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        KunaiEntity entity = new KunaiEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
        entity.setBaseDamage(BASE_PROJECTILE_DAMAGE);
        entity.pickup = AbstractArrow.Pickup.ALLOWED;
        return entity;
    }

    @Override
    public ProjectileItem.DispenseConfig createDispenseConfig() {
        return ProjectileItem.DispenseConfig.builder()
                .positionFunction((source, dir) -> DispenserBlock.getDispensePosition(source, 0.7D, new Vec3(0.0D, 0.1D, 0.0D)))
                .power(2.0F)
                .uncertainty(3.0F)
                .build();
    }
}
