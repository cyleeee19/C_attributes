package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackDataKey;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.api.AttackStreakSnapshot;
import com.cylee.cattributes.api.AttackType;
import com.cylee.cattributes.api.event.AttackCritEvent;
import com.cylee.cattributes.api.event.AttackHitEvent;
import com.cylee.cattributes.api.event.AttackMissEvent;
import com.cylee.cattributes.modifier.CritModifier;
import com.cylee.cattributes.modifier.DamageMultiplierModifier;
import com.cylee.cattributes.registry.ModAttributes;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central server-side tracker for active gun shots, bullet-to-shot bindings, and in-flight melee attacks.
 */
public final class AttackTracker {
    private static final Map<UUID, PendingGunShot> PENDING_GUN_SHOTS = new ConcurrentHashMap<>();
    private static final Map<UUID, AttackContext> BULLET_TO_CONTEXT = new ConcurrentHashMap<>();
    private static final Map<UUID, AttackContext> ACTIVE_MELEE_BY_TARGET = new ConcurrentHashMap<>();

    private AttackTracker() {}

    /**
     * Runs {@link AttackModifier#onAttackPrepare} on all modifiers and rolls crit using the entity's attributes.
     */
    public static void prepareAndRollCrit(AttackContext context) {
        for (AttackModifier modifier : context.getModifiersSnapshot()) {
            modifier.onAttackPrepare(context);
        }

        LivingEntity attacker = context.getAttacker();
        double totalCritChance = context.getStatValue(ModAttributes.CRIT_CHANCE.get());
        float totalCritDamage = (float) context.getStatValue(ModAttributes.CRIT_DAMAGE.get());
        boolean isCrit = attacker != null && attacker.getRandom().nextDouble() < totalCritChance;

        double totalUniversalMult = context.getStatValue(ModAttributes.UNIVERSAL_DAMAGE_MULTIPLIER.get());
        double totalSpecificMult = context.getAttackType() == AttackType.GUN
                ? context.getStatValue(ModAttributes.GUN_DAMAGE_MULTIPLIER.get())
                : context.getStatValue(ModAttributes.MELEE_DAMAGE_MULTIPLIER.get());
        float totalDamageMultiplier = (float) (totalUniversalMult * totalSpecificMult);

        context.setData(AttackDataKey.DAMAGE_MULTIPLIER, totalDamageMultiplier);
        context.addModifier(new DamageMultiplierModifier(totalDamageMultiplier));

        context.setData(AttackDataKey.IS_CRIT, isCrit);
        context.setData(AttackDataKey.CRIT_DAMAGE, totalCritDamage);
        context.addModifier(new CritModifier(isCrit, totalCritDamage));
    }

    public static void setPendingGunShot(UUID shooterId, AttackContext context, EntityModifierQueues.DrainedPair drained) {
        PendingGunShot previous = PENDING_GUN_SHOTS.put(shooterId, new PendingGunShot(context, drained));
        if (previous != null && previous.context.getSpawnedBulletCount() == 0) {
            EntityModifierQueues.refundFront(shooterId, previous.drained);
        }
    }

    public static void onBulletJoined(EntityKineticBullet bullet) {
        if (!(bullet.getOwner() instanceof LivingEntity shooter)) {
            return;
        }
        PendingGunShot pending = PENDING_GUN_SHOTS.get(shooter.getUUID());
        if (pending == null) {
            return;
        }
        AttackContext context = pending.context;
        context.registerBullet(bullet);
        BULLET_TO_CONTEXT.put(bullet.getUUID(), context);
        if (bullet instanceof BulletContextAccess access) {
            access.cattributes$setAttackContext(context);
        }
        for (AttackModifier modifier : context.getModifiersSnapshot()) {
            modifier.onBulletSpawn(context, bullet);
        }
    }

    @Nullable
    public static AttackContext getContextForBullet(EntityKineticBullet bullet) {
        if (bullet instanceof BulletContextAccess access) {
            AttackContext ctx = access.cattributes$getAttackContext();
            if (ctx != null) {
                return ctx;
            }
        }
        return BULLET_TO_CONTEXT.get(bullet.getUUID());
    }

    public static void onBulletLeft(EntityKineticBullet bullet) {
        AttackContext context = BULLET_TO_CONTEXT.remove(bullet.getUUID());
        if (context == null && bullet instanceof BulletContextAccess access) {
            context = access.cattributes$getAttackContext();
        }
        if (context == null) {
            return;
        }
        context.unregisterBullet(bullet.getUUID());
        if (!context.hasActiveBullets() && !context.hasHitAnyEntity()) {
            fireMiss(context);
        }
    }

    /**
     * Records a hit on streaks, runs all {@code onHitPre} modifiers, and posts {@link AttackHitEvent.Pre}
     * (and {@link AttackCritEvent} once per critting attack).
     */
    public static void handleHitPre(AttackContext context, AttackHitContext hit) {
        context.markHit();
        AttackStreakSnapshot streaks = AttackStreakTracker.recordHit(context, hit.getTarget());
        context.setData(AttackDataKey.STREAKS, streaks);

        for (AttackModifier modifier : context.getModifiersSnapshot()) {
            modifier.onHitPre(context, hit);
        }
        MinecraftForge.EVENT_BUS.post(new AttackHitEvent.Pre(context, hit, streaks));

        if (context.isCrit() && context.markCritEventPosted()) {
            MinecraftForge.EVENT_BUS.post(new AttackCritEvent(context, hit, streaks));
        }
    }

    /**
     * Runs all {@code onHitPost} modifiers and posts {@link AttackHitEvent.Post}.
     */
    public static void handleHitPost(AttackContext context, AttackHitContext hit) {
        AttackStreakSnapshot streaks = context.getStreaks();
        for (AttackModifier modifier : context.getModifiersSnapshot()) {
            modifier.onHitPost(context, hit);
        }
        MinecraftForge.EVENT_BUS.post(new AttackHitEvent.Post(context, hit, streaks));
    }

    public static void fireMiss(AttackContext context) {
        AttackStreakSnapshot previousStreaks = AttackStreakTracker.recordMiss(context.getAttackerId());
        context.setData(AttackDataKey.STREAKS, previousStreaks);
        for (AttackModifier modifier : context.getModifiersSnapshot()) {
            modifier.onMiss(context);
        }
        MinecraftForge.EVENT_BUS.post(new AttackMissEvent(context, previousStreaks));
    }

    public static void setActiveMeleeContext(UUID targetId, AttackContext context) {
        ACTIVE_MELEE_BY_TARGET.put(targetId, context);
    }

    @Nullable
    public static AttackContext peekActiveMeleeContext(UUID targetId) {
        return ACTIVE_MELEE_BY_TARGET.get(targetId);
    }

    @Nullable
    public static AttackContext pollActiveMeleeContext(UUID targetId) {
        return ACTIVE_MELEE_BY_TARGET.remove(targetId);
    }

    public static void onServerTickEnd(long currentTick) {
        Iterator<Map.Entry<UUID, PendingGunShot>> it = PENDING_GUN_SHOTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PendingGunShot> entry = it.next();
            PendingGunShot pending = entry.getValue();
            if (currentTick >= pending.context.getCreatedTick()) {
                if (pending.context.getSpawnedBulletCount() == 0) {
                    EntityModifierQueues.refundFront(entry.getKey(), pending.drained);
                }
                it.remove();
            }
        }
        ACTIVE_MELEE_BY_TARGET.clear();
    }

    public static void clearAll() {
        PENDING_GUN_SHOTS.clear();
        BULLET_TO_CONTEXT.clear();
        ACTIVE_MELEE_BY_TARGET.clear();
        EntityModifierQueues.clearAll();
        MagazineTracker.clearAll();
        AttackStreakTracker.clearAll();
        LifestealTracker.clearAll();
    }

    private record PendingGunShot(AttackContext context, EntityModifierQueues.DrainedPair drained) {}
}
