package com.cylee.cattributes.api;

import com.cylee.cattributes.core.AttackStreakTracker;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

/**
 * Public API for querying or resetting an entity's gun + melee hit and crit streaks.
 */
public final class AttackStreaks {
    private AttackStreaks() {}

    public static AttackStreakSnapshot get(LivingEntity attacker) {
        if (attacker == null) {
            return AttackStreakSnapshot.EMPTY;
        }
        return AttackStreakTracker.getSnapshot(attacker.getUUID());
    }

    public static AttackStreakSnapshot get(UUID attackerId) {
        if (attackerId == null) {
            return AttackStreakSnapshot.EMPTY;
        }
        return AttackStreakTracker.getSnapshot(attackerId);
    }

    public static void reset(LivingEntity attacker) {
        if (attacker != null) {
            AttackStreakTracker.reset(attacker.getUUID());
        }
    }
}
