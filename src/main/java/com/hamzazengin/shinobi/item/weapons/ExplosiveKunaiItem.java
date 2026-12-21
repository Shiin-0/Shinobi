package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.entity.projectile.ExplosiveKunaiEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Explosive kunai weapon that throws an {@link ExplosiveKunaiEntity} and detonates
 * on melee hits against living targets.
 */
public class ExplosiveKunaiItem extends KunaiItem {

    public ExplosiveKunaiItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createShootingEntity(Level worldIn, Player playerIn) {
        return new ExplosiveKunaiEntity(worldIn, playerIn);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        ExplosiveKunaiEntity entity = new ExplosiveKunaiEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
        entity.setBaseDamage(BASE_PROJECTILE_DAMAGE);
        entity.pickup = AbstractArrow.Pickup.DISALLOWED;
        return entity;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker == null) {
            return;
        }
        boolean isCreative = attacker instanceof Player player && player.getAbilities().instabuild;
        if (!isCreative) {
            stack.shrink(1);
        }
        if (!attacker.level().isClientSide()) {
            ExplosiveKunaiEntity.explodeAt(target.level(), target.position(), attacker);
        }
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
        return super.use(worldIn, playerIn, handIn);
    }
}
