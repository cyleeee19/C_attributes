package com.cylee.cattributes.api.event;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackStreakSnapshot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;

/**
 * Posted on {@link net.minecraftforge.common.MinecraftForge#EVENT_BUS} (server-side)
 * when an attack misses:
 * - For guns: every spawned {@link com.tacz.guns.entity.EntityKineticBullet} from the shot has left the level without hitting an entity.
 * - For melee: the player swung at empty air (LeftClickEmpty).
 */
public class AttackMissEvent extends Event {
    private final AttackContext context;
    private final AttackStreakSnapshot previousStreaks;

    public AttackMissEvent(AttackContext context, AttackStreakSnapshot previousStreaks) {
        this.context = context;
        this.previousStreaks = previousStreaks;
    }

    public AttackContext getContext() {
        return context;
    }

    /**
     * The attacker's hit/crit streaks immediately before this miss reset them to 0.
     */
    public AttackStreakSnapshot getPreviousStreaks() {
        return previousStreaks;
    }

    @Nullable
    public LivingEntity getAttacker() {
        return context.getAttacker();
    }
}
