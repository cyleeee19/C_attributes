package com.cylee.cattributes.api;

import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.resources.ResourceLocation;

/**
 * Extensible modifier interface that can be queued on an entity and attached to an {@link AttackContext}.
 * External mods can implement this interface to add custom effects (lifesteal, armor shred, etc.).
 */
public interface AttackModifier {
    /**
     * Unique identifier for this modifier type (used for stacking/merging and lookup).
     */
    ResourceLocation getId();

    /**
     * Called when an attack is created and queued modifiers have been drained,
     * before crit rolling occurs.
     */
    default void onAttackPrepare(AttackContext context) {}

    /**
     * Called when each {@link EntityKineticBullet} is spawned for a gun shot.
     */
    default void onBulletSpawn(AttackContext context, EntityKineticBullet bullet) {}

    /**
     * Called before damage is finalized (TaCZ EntityHurtByGunEvent.Pre or Forge LivingHurtEvent).
     */
    default void onHitPre(AttackContext context, AttackHitContext hit) {}

    /**
     * Called after damage is applied (TaCZ EntityHurtByGunEvent.Post or Forge LivingDamageEvent).
     */
    default void onHitPost(AttackContext context, AttackHitContext hit) {}

    /**
     * Called when an attack misses (all gun bullets expire/discard with 0 entity hits, or melee LeftClickEmpty).
     */
    default void onMiss(AttackContext context) {}

    /**
     * Combines two modifiers with the same {@link #getId()} when merged into the same attack bucket.
     * Defaults to replacing the existing modifier with {@code other}.
     */
    default AttackModifier merge(AttackModifier other) {
        return other;
    }
}
