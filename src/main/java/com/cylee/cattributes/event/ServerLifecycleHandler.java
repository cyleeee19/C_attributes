package com.cylee.cattributes.event;

import com.cylee.cattributes.core.AttackStreakTracker;
import com.cylee.cattributes.core.AttackTracker;
import com.cylee.cattributes.core.JumpCritTracker;
import com.cylee.cattributes.core.LifestealTracker;
import com.cylee.cattributes.core.TimedAttributeTracker;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ServerLifecycleHandler {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            long gameTime = event.getServer().overworld().getGameTime();
            AttackTracker.onServerTickEnd(gameTime);
            TimedAttributeTracker.tick(event.getServer(), gameTime);
            JumpCritTracker.tick(gameTime);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            AttackStreakTracker.reset(event.getEntity().getUUID());
            LifestealTracker.reset(event.getEntity().getUUID());
            TimedAttributeTracker.removeEntityRecords(event.getEntity().getUUID());
            JumpCritTracker.removeTimed(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        AttackTracker.clearAll();
        TimedAttributeTracker.clearAll();
        JumpCritTracker.clearAll();
    }
}
