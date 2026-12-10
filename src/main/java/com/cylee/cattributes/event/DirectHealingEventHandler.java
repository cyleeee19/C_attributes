package com.cylee.cattributes.event;

import com.cylee.cattributes.registry.ModAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Applies uncapped direct HP/s healing from {@code cattributes:direct_hps}.
 * Heals smoothly every 5 ticks (0.25s) by {@code direct_hps * 0.25} and never interacts with {@code lifesteal_cap}.
 */
public final class DirectHealingEventHandler {
    private static final int INTERVAL_TICKS = 5;

    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !entity.isAlive()) {
            return;
        }
        if (entity.tickCount % INTERVAL_TICKS != 0) {
            return;
        }
        if (entity.getHealth() >= entity.getMaxHealth()) {
            return;
        }
        if (!entity.getAttributes().hasAttribute(ModAttributes.DIRECT_HPS.get())) {
            return;
        }
        double hps = entity.getAttributeValue(ModAttributes.DIRECT_HPS.get());
        if (hps <= 0.0D) {
            return;
        }
        float healAmount = (float) (hps * (INTERVAL_TICKS / 20.0D));
        if (healAmount > 0.0F) {
            entity.heal(healAmount);
        }
    }
}
