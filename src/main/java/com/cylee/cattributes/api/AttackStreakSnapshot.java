package com.cylee.cattributes.api;

import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Immutable snapshot of an attacker's hit and crit streaks across both gun and melee attacks.
 */
public record AttackStreakSnapshot(
        int consecutiveHits,
        int consecutiveCrits,
        @Nullable UUID lastTargetId,
        int consecutiveHitsOnTarget,
        int consecutiveCritsOnTarget
) {
    public static final AttackStreakSnapshot EMPTY = new AttackStreakSnapshot(0, 0, null, 0, 0);

    /**
     * Returns consecutive hits against {@code target}, or 0 if {@code target} is not the current streak target.
     */
    public int hitsOn(@Nullable Entity target) {
        return target != null && target.getUUID().equals(lastTargetId) ? consecutiveHitsOnTarget : 0;
    }

    /**
     * Returns consecutive crits against {@code target}, or 0 if {@code target} is not the current streak target.
     */
    public int critsOn(@Nullable Entity target) {
        return target != null && target.getUUID().equals(lastTargetId) ? consecutiveCritsOnTarget : 0;
    }
}
