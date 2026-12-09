package com.cylee.cattributes.api;

import com.cylee.cattributes.core.EntityModifierQueues;
import net.minecraft.world.entity.LivingEntity;

/**
 * Public API for queueing {@link AttackModifier}s on entities.
 *
 * <p>Channels:
 * <ul>
 *     <li>{@link AttackChannel#GUN} - drained on TaCZ gun shots.</li>
 *     <li>{@link AttackChannel#MELEE} - drained on melee hits and empty melee swings.</li>
 *     <li>{@link AttackChannel#UNIVERSAL} - drained alongside GUN on gun shots, and alongside MELEE on melee attacks.</li>
 * </ul>
 */
public final class AttackModifierQueue {
    private AttackModifierQueue() {}

    /**
     * Queues a modifier for the very next attack on the given channel (merges into slot 0).
     */
    public static void queueNext(LivingEntity entity, AttackChannel channel, AttackModifier modifier) {
        EntityModifierQueues.queueAtOffset(entity.getUUID(), channel, 0, modifier);
    }

    /**
     * Queues a modifier for the {@code offset}-th future attack on the given channel (0 = next attack, 1 = attack after that).
     */
    public static void queueAtOffset(LivingEntity entity, AttackChannel channel, int offset, AttackModifier modifier) {
        EntityModifierQueues.queueAtOffset(entity.getUUID(), channel, offset, modifier);
    }

    /**
     * Appends each modifier into its own consecutive slot at the back of the given channel's queue.
     * Example: passing {@code (+0.5 crit, +0.1 crit)} applies +0.5 to the next shot and +0.1 to the shot after.
     */
    public static void queueSequential(LivingEntity entity, AttackChannel channel, AttackModifier... modifiers) {
        EntityModifierQueues.queueSequential(entity.getUUID(), channel, modifiers);
    }

    /**
     * Queues the same modifier into each of the next {@code count} attacks (slots 0 .. count - 1) on the given channel.
     */
    public static void queueForNextN(LivingEntity entity, AttackChannel channel, int count, AttackModifier modifier) {
        EntityModifierQueues.queueForNextN(entity.getUUID(), channel, count, modifier);
    }

    /**
     * Clears all queued modifiers for an entity across all channels.
     */
    public static void clear(LivingEntity entity) {
        EntityModifierQueues.clear(entity.getUUID());
    }
}
