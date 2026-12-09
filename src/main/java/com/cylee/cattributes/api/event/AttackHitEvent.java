package com.cylee.cattributes.api.event;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackStreakSnapshot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;

/**
 * Unified server-side hit event posted on {@link net.minecraftforge.common.MinecraftForge#EVENT_BUS}
 * for both TaCZ gun hits and melee hits.
 */
public abstract class AttackHitEvent extends Event {
    private final AttackContext context;
    private final AttackHitContext hit;
    private final AttackStreakSnapshot streaks;

    protected AttackHitEvent(AttackContext context, AttackHitContext hit, AttackStreakSnapshot streaks) {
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

    public boolean isCrit() {
        return context.isCrit();
    }

    /**
     * Fired after {@code onHitPre} modifiers have run (damage can still be adjusted via {@code getHit().setDamage(...)}).
     */
    public static final class Pre extends AttackHitEvent {
        public Pre(AttackContext context, AttackHitContext hit, AttackStreakSnapshot streaks) {
            super(context, hit, streaks);
        }
    }

    /**
     * Fired after damage is applied and {@code onHitPost} modifiers have run.
     */
    public static final class Post extends AttackHitEvent {
        public Post(AttackContext context, AttackHitContext hit, AttackStreakSnapshot streaks) {
            super(context, hit, streaks);
        }
    }
}
