package com.cylee.cattributes.mixin;

import com.cylee.cattributes.core.MagazineTracker;
import com.tacz.guns.client.gameplay.LocalPlayerShoot;
import com.tacz.guns.resource.pojo.data.gun.BurstData;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = LocalPlayerShoot.class, remap = false)
public abstract class LocalPlayerShootMixin {
    @Shadow
    @Final
    private LocalPlayer player;

    @Redirect(
            method = "getCoolDown",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tacz/guns/resource/pojo/data/gun/BurstData;getMinInterval()D"
            )
    )
    private double cattributes$scaleClientBurstMinInterval(BurstData burstData) {
        double rpmMult = MagazineTracker.getEffectiveRpmMultiplier(this.player, this.player.getMainHandItem());
        return burstData.getMinInterval() / rpmMult;
    }
}
