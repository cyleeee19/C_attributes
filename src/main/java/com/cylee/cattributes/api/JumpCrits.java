package com.cylee.cattributes.api;

import com.cylee.cattributes.core.JumpCritTracker;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * Public API for permanently or temporarily enabling/disabling vanilla jump crits on an entity.
 * Resolution order: active timed override > permanent entity override > {@code allowVanillaJumpCrits} gamerule.
 */
public final class JumpCrits {
    private JumpCrits() {}

    public static void setPermanent(LivingEntity entity, boolean allowed) {
        JumpCritTracker.setPermanent(entity, allowed);
    }

    public static void setTimed(LivingEntity entity, boolean allowed, double durationSeconds) {
        JumpCritTracker.setTimed(entity, allowed, durationSeconds, null);
    }

    public static void setTimed(LivingEntity entity, boolean allowed, double durationSeconds, @Nullable String key) {
        JumpCritTracker.setTimed(entity, allowed, durationSeconds, key);
    }

    /**
     * Clears both permanent and timed overrides so the entity falls back to the world gamerule.
     */
    public static void reset(LivingEntity entity) {
        JumpCritTracker.reset(entity);
    }

    public static boolean isAllowed(LivingEntity entity) {
        return JumpCritTracker.isAllowed(entity);
    }
}
