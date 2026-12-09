package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackStreakSnapshot;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks per-attacker hit and crit streaks across both gun and melee attacks.
 * Shotgun- and pierce-safe: each {@link AttackContext} advances global streaks once,
 * and advances target-specific streaks at most once per distinct target hit.
 */
public final class AttackStreakTracker {
    private static final Map<UUID, StreakState> STATES = new ConcurrentHashMap<>();

    private AttackStreakTracker() {}

    public static AttackStreakSnapshot getSnapshot(UUID attackerId) {
        StreakState state = STATES.get(attackerId);
        if (state == null) {
            return AttackStreakSnapshot.EMPTY;
        }
        synchronized (state) {
            return state.snapshot();
        }
    }

    /**
     * Records a hit for {@code context} against {@code target} and returns the updated snapshot.
     */
    public static AttackStreakSnapshot recordHit(AttackContext context, @Nullable Entity target) {
        StreakState state = STATES.computeIfAbsent(context.getAttackerId(), id -> new StreakState());
        synchronized (state) {
            boolean isCrit = context.isCrit();
            if (context.markGlobalStreakUpdated()) {
                state.consecutiveHits++;
                if (isCrit) {
                    state.consecutiveCrits++;
                } else {
                    state.consecutiveCrits = 0;
                }
            }

            if (target != null && context.markTargetHit(target.getUUID())) {
                UUID targetId = target.getUUID();
                if (targetId.equals(state.lastTargetId)) {
                    state.consecutiveHitsOnTarget++;
                    if (isCrit) {
                        state.consecutiveCritsOnTarget++;
                    } else {
                        state.consecutiveCritsOnTarget = 0;
                    }
                } else {
                    state.lastTargetId = targetId;
                    state.consecutiveHitsOnTarget = 1;
                    state.consecutiveCritsOnTarget = isCrit ? 1 : 0;
                }
            }

            return state.snapshot();
        }
    }

    /**
     * Resets all streaks for {@code attackerId} on a miss and returns the snapshot from just before the reset.
     */
    public static AttackStreakSnapshot recordMiss(UUID attackerId) {
        StreakState state = STATES.remove(attackerId);
        if (state == null) {
            return AttackStreakSnapshot.EMPTY;
        }
        synchronized (state) {
            return state.snapshot();
        }
    }

    public static void reset(UUID attackerId) {
        STATES.remove(attackerId);
    }

    public static void clearAll() {
        STATES.clear();
    }

    private static final class StreakState {
        int consecutiveHits = 0;
        int consecutiveCrits = 0;
        @Nullable
        UUID lastTargetId = null;
        int consecutiveHitsOnTarget = 0;
        int consecutiveCritsOnTarget = 0;

        AttackStreakSnapshot snapshot() {
            return new AttackStreakSnapshot(
                    consecutiveHits,
                    consecutiveCrits,
                    lastTargetId,
                    consecutiveHitsOnTarget,
                    consecutiveCritsOnTarget
            );
        }
    }
}
