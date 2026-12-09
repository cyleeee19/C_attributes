package com.cylee.cattributes.network;

import com.cylee.cattributes.api.AttackChannel;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackType;
import com.cylee.cattributes.core.AttackTracker;
import com.cylee.cattributes.core.EntityModifierQueues;
import com.tacz.guns.api.item.IGun;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class C2SMeleeMissPacket {
    public C2SMeleeMissPacket() {}

    public static void encode(C2SMeleeMissPacket msg, FriendlyByteBuf buf) {}

    public static C2SMeleeMissPacket decode(FriendlyByteBuf buf) {
        return new C2SMeleeMissPacket();
    }

    public static void handle(C2SMeleeMissPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null || player.isSpectator()) {
                return;
            }
            if (player.getMainHandItem().getItem() instanceof IGun) {
                return;
            }
            if (!(player.level() instanceof ServerLevel serverLevel)) {
                return;
            }

            EntityModifierQueues.DrainedPair drained = EntityModifierQueues.drain(player.getUUID(), AttackChannel.MELEE);
            AttackContext attackContext = new AttackContext(
                    AttackType.MELEE,
                    player,
                    player.getUUID(),
                    player.getMainHandItem(),
                    null,
                    serverLevel.getGameTime(),
                    drained.mergedModifiers()
            );

            AttackTracker.prepareAndRollCrit(attackContext);
            AttackTracker.fireMiss(attackContext);
        });
        ctx.setPacketHandled(true);
    }
}
