package com.cylee.cattributes.event;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.core.AttackTracker;
import com.cylee.cattributes.core.LifestealTracker;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Applies post-armor lifesteal healing on {@link LivingDamageEvent} for both TaCZ guns and melee attacks.
 */
public final class LifestealEventHandler {

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public void onLivingDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || !(target.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        float damage = event.getAmount();
        if (damage <= 0.0F) {
            return;
        }

        DamageSource source = event.getSource();
        AttackContext context = null;
        LivingEntity attacker = null;

        if (source.getDirectEntity() instanceof EntityKineticBullet bullet) {
            context = AttackTracker.getContextForBullet(bullet);
            if (context != null && context.getAttacker() != null) {
                attacker = context.getAttacker();
            } else if (bullet.getOwner() instanceof LivingEntity owner) {
                attacker = owner;
            }
        } else {
            context = AttackTracker.peekActiveMeleeContext(target.getUUID());
            if (context != null && context.getAttacker() != null) {
                attacker = context.getAttacker();
            } else if (source.getEntity() instanceof LivingEntity sourceLiving) {
                attacker = sourceLiving;
            }
        }

        if (attacker == null || attacker == target) {
            return;
        }

        LifestealTracker.applyLifesteal(attacker, context, damage, serverLevel.getGameTime());
    }
}
