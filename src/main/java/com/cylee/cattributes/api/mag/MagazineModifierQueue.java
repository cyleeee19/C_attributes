package com.cylee.cattributes.api.mag;

import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.core.MagazineTracker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Public API for attaching and queueing magazine-scoped modifiers on a TaCZ gun {@link ItemStack}.
 */
public final class MagazineModifierQueue {
    private MagazineModifierQueue() {}

    /**
     * Adds a modifier to the gun's currently loaded magazine (active until the next reload finishes).
     */
    public static void addCurrentMag(ItemStack gunStack, MagazineModifier modifier) {
        MagazineTracker.addCurrentMag(gunStack, modifier);
    }

    /**
     * Queues a modifier for the next magazine (activates when the next reload completes).
     */
    public static void queueNextMag(ItemStack gunStack, MagazineModifier modifier) {
        MagazineTracker.queueMagAtOffset(gunStack, 0, modifier);
    }

    /**
     * Queues a modifier for the {@code offset}-th future magazine (0 = next reload, 1 = reload after that).
     */
    public static void queueMagAtOffset(ItemStack gunStack, int offset, MagazineModifier modifier) {
        MagazineTracker.queueMagAtOffset(gunStack, offset, modifier);
    }

    /**
     * Queues a modifier for the next {@code count} magazines (slots 0 .. count - 1).
     */
    public static void queueForNextNMags(ItemStack gunStack, int count, MagazineModifier modifier) {
        MagazineTracker.queueForNextNMags(gunStack, count, modifier);
    }

    /**
     * Queues a reload modifier for the next reload (e.g. +35% reload speed on next reload).
     */
    public static void queueNextReload(ItemStack gunStack, AttackModifier modifier) {
        MagazineTracker.queueReloadAtOffset(gunStack, 0, modifier);
    }

    /**
     * Queues a reload modifier for the {@code offset}-th future reload.
     */
    public static void queueReloadAtOffset(ItemStack gunStack, int offset, AttackModifier modifier) {
        MagazineTracker.queueReloadAtOffset(gunStack, offset, modifier);
    }

    /**
     * Queues a reload modifier for the next {@code count} reloads.
     */
    public static void queueForNextNReloads(ItemStack gunStack, int count, AttackModifier modifier) {
        MagazineTracker.queueForNextNReloads(gunStack, count, modifier);
    }

    /**
     * Queues a modifier for the next magazine on whichever gun {@code entity} finishes reloading first.
     */
    public static void queueNextMag(LivingEntity entity, MagazineModifier modifier) {
        if (entity != null) {
            MagazineTracker.queueEntityMagAtOffset(entity.getUUID(), 0, modifier);
        }
    }

    /**
     * Queues a modifier for the {@code offset}-th future magazine reloaded by {@code entity} (any gun).
     */
    public static void queueMagAtOffset(LivingEntity entity, int offset, MagazineModifier modifier) {
        if (entity != null) {
            MagazineTracker.queueEntityMagAtOffset(entity.getUUID(), offset, modifier);
        }
    }

    /**
     * Queues a modifier for the next {@code count} magazines reloaded by {@code entity} (any gun).
     */
    public static void queueForNextNMags(LivingEntity entity, int count, MagazineModifier modifier) {
        if (entity != null) {
            MagazineTracker.queueEntityForNextNMags(entity.getUUID(), count, modifier);
        }
    }

    /**
     * Queues a reload modifier for the next reload started by {@code entity} (any gun).
     */
    public static void queueNextReload(LivingEntity entity, AttackModifier modifier) {
        if (entity != null) {
            MagazineTracker.queueEntityReloadAtOffset(entity.getUUID(), 0, modifier);
        }
    }

    /**
     * Queues a reload modifier for the {@code offset}-th future reload started by {@code entity} (any gun).
     */
    public static void queueReloadAtOffset(LivingEntity entity, int offset, AttackModifier modifier) {
        if (entity != null) {
            MagazineTracker.queueEntityReloadAtOffset(entity.getUUID(), offset, modifier);
        }
    }

    /**
     * Queues a reload modifier for the next {@code count} reloads started by {@code entity} (any gun).
     */
    public static void queueForNextNReloads(LivingEntity entity, int count, AttackModifier modifier) {
        if (entity != null) {
            MagazineTracker.queueEntityForNextNReloads(entity.getUUID(), count, modifier);
        }
    }

    /**
     * Clears all pending entity-level magazine and reload modifiers for {@code entity}.
     */
    public static void clear(LivingEntity entity) {
        if (entity != null) {
            MagazineTracker.clearEntity(entity.getUUID());
        }
    }

    /**
     * Clears all active and queued magazine/reload modifiers on the given gun stack.
     */
    public static void clear(ItemStack gunStack) {
        MagazineTracker.clear(gunStack);
    }
}
