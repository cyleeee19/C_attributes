package com.cylee.cattributes.api.event;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackStreakSnapshot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;

/**
 * Posted once per critting attack on {@link net.minecraftforge.common.MinecraftForge#EVENT_BUS} (server-side)
 * when a gun shot or melee attack lands a critical hit.
 */
public class AttackCritEvent extends Event {
    private final AttackContext context;
    private final AttackHitContext hit;
    private final AttackStreakSnapshot streaks;

    public AttackCritEvent(AttackContext context, AttackHitContext hit, AttackStreakSnapshot streaks) {
        this.context = context;
        this.hit = hit;
        this.streaks = streaks;
    }

    public AttackContext getContext() {
        return context;
    }

    public AttackHitContext getHit() {
        return hit;
    }

    public AttackStreakSnapshot getStreaks() {
        return streaks;
    }

    @Nullable
    public LivingEntity getAttacker() {
        return hit.getAttacker() != null ? hit.getAttacker() : context.getAttacker();
    }
}
