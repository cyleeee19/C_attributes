package com.cylee.cattributes.event;

import com.cylee.cattributes.network.C2SMeleeMissPacket;
import com.cylee.cattributes.network.ModNetwork;
import com.tacz.guns.api.item.IGun;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ClientInputHandler {

    @SubscribeEvent
    public void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        // Ignore empty left-clicks while holding a TaCZ gun (left-click fires the gun)
        if (event.getItemStack().getItem() instanceof IGun) {
            return;
        }
        ModNetwork.sendToServer(new C2SMeleeMissPacket());
    }
}
