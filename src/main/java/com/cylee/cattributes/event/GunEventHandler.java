package com.cylee.cattributes.event;

import com.cylee.cattributes.api.AttackChannel;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.api.AttackType;
import com.cylee.cattributes.core.AttackTracker;
import com.cylee.cattributes.core.EntityModifierQueues;
import com.cylee.cattributes.core.MagazineTracker;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class GunEventHandler {

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public void onGunFire(GunFireEvent event) {
        if (event.getLogicalSide().isClient()) {
            return;
        }
        LivingEntity shooter = event.getShooter();
        if (shooter == null || !(shooter.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        ItemStack gunStack = event.getGunItemStack();
        ResourceLocation gunId = gunStack.getItem() instanceof IGun iGun ? iGun.getGunId(gunStack) : null;

        EntityModifierQueues.DrainedPair drained = EntityModifierQueues.drain(shooter.getUUID(), AttackChannel.GUN);
        AttackContext context = new AttackContext(
                AttackType.GUN,
                shooter,
                shooter.getUUID(),
                gunStack,
                gunId,
                serverLevel.getGameTime(),
                drained.mergedModifiers()
        );
        for (AttackModifier magMod : MagazineTracker.collectModifiersForShot(gunStack)) {
            context.addModifier(magMod);
        }

        AttackTracker.prepareAndRollCrit(context);
        AttackTracker.setPendingGunShot(shooter.getUUID(), context, drained);
    }

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof EntityKineticBullet bullet) {
            AttackTracker.onBulletJoined(bullet);
        }
    }

    @SubscribeEvent
    public void onEntityHurtByGunPre(EntityHurtByGunEvent.Pre event) {
        if (event.getLogicalSide().isClient()) {
            return;
        }
        if (!(event.getBullet() instanceof EntityKineticBullet bullet)) {
            return;
        }
        AttackContext context = AttackTracker.getContextForBullet(bullet);
        if (context == null) {
            return;
        }
        AttackTracker.handleHitPre(context, AttackHitContext.fromGunPre(event));
    }

    @SubscribeEvent
    public void onEntityHurtByGunPost(EntityHurtByGunEvent.Post event) {
        if (event.getLogicalSide().isClient()) {
            return;
        }
        if (!(event.getBullet() instanceof EntityKineticBullet bullet)) {
            return;
        }
        AttackContext context = AttackTracker.getContextForBullet(bullet);
        if (context == null) {
            return;
        }
        AttackTracker.handleHitPost(context, AttackHitContext.fromGunPost(event));
    }

    @SubscribeEvent
    public void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof EntityKineticBullet bullet) {
            AttackTracker.onBulletLeft(bullet);
        }
    }
}
