package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackDataKey;
import com.cylee.cattributes.registry.ModAttributes;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks per-entity 20-tick lifesteal healing windows and applies lifesteal healing
 * (supporting both the entity's 20-tick cap and independent per-attack caps).
 */
public final class LifestealTracker {
    public static final long WINDOW_TICKS = 20L;
    private static final Map<UUID, WindowState> WINDOWS = new ConcurrentHashMap<>();

    private LifestealTracker() {}

    /**
     * Applies lifesteal healing for a damage event using {@code context} (if present) or the attacker's live attributes.
     *
     * @return the actual HP healed
     */
    public static float applyLifesteal(
            LivingEntity attacker,
            @Nullable AttackContext context,
            float damageDealt,
            long currentTick
    ) {
        if (attacker == null || !attacker.isAlive() || damageDealt <= 0.0F) {
            return 0.0F;
        }

        double lifesteal;
        if (context != null) {
            lifesteal = context.getStatValue(ModAttributes.LIFESTEAL.get());
        } else if (attacker.getAttributes().hasAttribute(ModAttributes.LIFESTEAL.get())) {
            lifesteal = attacker.getAttributeValue(ModAttributes.LIFESTEAL.get());
        } else {
            lifesteal = 0.0D;
        }

        if (lifesteal <= 0.0D) {
            return 0.0F;
        }

        float rawHeal = (float) (damageDealt * lifesteal);
        if (rawHeal <= 0.0F) {
            return 0.0F;
        }

        // Independent per-attack cap: tracked on the AttackContext itself, independent of the entity's 20-tick window
        if (context != null) {
            Optional<Float> independentCapOpt = context.getData(AttackDataKey.LIFESTEAL_INDEPENDENT_CAP);
            if (independentCapOpt.isPresent()) {
                float independentCap = Math.max(0.0F, independentCapOpt.get());
                float remaining = Math.max(0.0F, independentCap - context.getIndependentLifestealHealed());
                if (remaining <= 0.0F) {
                    return 0.0F;
                }
                float actualHeal = Math.min(rawHeal, remaining);
                context.addIndependentLifestealHealed(actualHeal);
                attacker.heal(actualHeal);
                return actualHeal;
            }
        }

        // Standard 20-tick window cap
        double cap;
        if (context != null) {
            cap = context.getStatValue(ModAttributes.LIFESTEAL_CAP.get());
        } else if (attacker.getAttributes().hasAttribute(ModAttributes.LIFESTEAL_CAP.get())) {
            cap = attacker.getAttributeValue(ModAttributes.LIFESTEAL_CAP.get());
        } else {
            cap = ModAttributes.LIFESTEAL_CAP.get().getDefaultValue();
        }
        return applyWindowedHeal(attacker, rawHeal, (float) Math.max(0.0D, cap), currentTick);
    }

    public static float applyWindowedHeal(LivingEntity attacker, float rawHeal, float cap, long currentTick) {
        if (rawHeal <= 0.0F || cap <= 0.0F) {
            return 0.0F;
        }
        WindowState state = WINDOWS.computeIfAbsent(attacker.getUUID(), id -> new WindowState(currentTick));
        synchronized (state) {
            if (currentTick - state.windowStartTick >= WINDOW_TICKS) {
                state.windowStartTick = currentTick;
                state.healedInWindow = 0.0F;
            }
            float remaining = Math.max(0.0F, cap - state.healedInWindow);
            if (remaining <= 0.0F) {
                return 0.0F;
            }
            float actualHeal = Math.min(rawHeal, remaining);
            state.healedInWindow += actualHeal;
            attacker.heal(actualHeal);
            return actualHeal;
        }
    }

    public static void reset(UUID entityId) {
        if (entityId != null) {
            WINDOWS.remove(entityId);
        }
    }

    public static void clearAll() {
        WINDOWS.clear();
    }

    private static final class WindowState {
        long windowStartTick;
        float healedInWindow;

        WindowState(long startTick) {
            this.windowStartTick = startTick;
            this.healedInWindow = 0.0F;
        }
    }
}
