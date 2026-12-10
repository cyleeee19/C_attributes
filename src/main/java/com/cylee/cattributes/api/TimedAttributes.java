package com.cylee.cattributes.api;

import com.cylee.cattributes.core.TimedAttributeTracker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import javax.annotation.Nullable;

/**
 * Public API for applying temporary (timed) transient attribute modifiers to entities.
 * Works with any Minecraft or modded {@link Attribute} (e.g. {@code cattributes:direct_hps},
 * {@code cattributes:rpm_multiplier}, {@code minecraft:generic.movement_speed}).
 */
public final class TimedAttributes {
    private TimedAttributes() {}

    /**
     * Applies a stackable timed attribute modifier for {@code durationSeconds} seconds.
     */
    public static boolean apply(
            LivingEntity entity,
            Attribute attribute,
            double amount,
            AttributeModifier.Operation operation,
            double durationSeconds
    ) {
        return TimedAttributeTracker.apply(entity, attribute, amount, operation, durationSeconds, null);
    }

    /**
     * Applies a timed attribute modifier for {@code durationSeconds} seconds.
     * If {@code key} is non-null and an active modifier with the same key already exists on {@code entity},
     * it is replaced/refreshed instead of stacking.
     */
    public static boolean apply(
            LivingEntity entity,
            Attribute attribute,
            double amount,
            AttributeModifier.Operation operation,
            double durationSeconds,
            @Nullable String key
    ) {
        return TimedAttributeTracker.apply(entity, attribute, amount, operation, durationSeconds, key);
    }

    /**
     * Removes all active timed attribute modifiers tracked on {@code entity}.
     */
    public static void clear(LivingEntity entity) {
        if (entity != null) {
            TimedAttributeTracker.clearEntity(entity);
        }
    }
}
