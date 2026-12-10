package com.cylee.cattributes.event;

import com.cylee.cattributes.api.AttackChannel;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackType;
import com.cylee.cattributes.core.AttackTracker;
import com.cylee.cattributes.core.EntityModifierQueues;
import com.cylee.cattributes.core.JumpCritTracker;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class MeleeEventHandler {

    @SubscribeEvent
    public void onVanillaCriticalHit(CriticalHitEvent event) {
        if (!JumpCritTracker.isAllowed(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || !(target.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!isMeleeDamage(source)) {
            return;
        }
        LivingEntity attacker = (LivingEntity) source.getDirectEntity();
        if (attacker == null) {
            return;
        }

        EntityModifierQueues.DrainedPair drained = EntityModifierQueues.drain(attacker.getUUID(), AttackChannel.MELEE);
        AttackContext context = new AttackContext(
                AttackType.MELEE,
                attacker,
                attacker.getUUID(),
                attacker.getMainHandItem(),
                null,
                serverLevel.getGameTime(),
                drained.mergedModifiers()
        );

        AttackTracker.prepareAndRollCrit(context);
        AttackTracker.handleHitPre(context, AttackHitContext.fromMeleePre(event, attacker));

        AttackTracker.setActiveMeleeContext(target.getUUID(), context);
    }

    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }
        AttackContext context = AttackTracker.peekActiveMeleeContext(target.getUUID());
        if (context == null) {
            return;
        }
        LivingEntity attacker = context.getAttacker();
        if (attacker == null) {
            return;
        }
        AttackTracker.handleHitPost(context, AttackHitContext.fromMeleePost(event, attacker));
    }

    private static boolean isMeleeDamage(DamageSource source) {
        if (source.getDirectEntity() instanceof EntityKineticBullet) {
            return false;
        }
        if (source.getEntity() == null || source.getDirectEntity() != source.getEntity()) {
            return false;
        }
        if (!(source.getDirectEntity() instanceof LivingEntity)) {
            return false;
        }
        String msgId = source.getMsgId();
        return "player".equals(msgId) || "mob".equals(msgId);
    }
}
