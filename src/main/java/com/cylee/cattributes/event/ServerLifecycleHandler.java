package com.cylee.cattributes.event;

import com.cylee.cattributes.core.AttackStreakTracker;
import com.cylee.cattributes.core.AttackTracker;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ServerLifecycleHandler {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            AttackTracker.onServerTickEnd(event.getServer().overworld().getGameTime());
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            AttackStreakTracker.reset(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        AttackTracker.clearAll();
    }
}
