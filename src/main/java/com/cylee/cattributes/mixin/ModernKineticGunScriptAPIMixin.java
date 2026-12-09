package com.cylee.cattributes.mixin;

import com.cylee.cattributes.core.MagazineTracker;
import com.cylee.cattributes.core.ShooterDataHolderAccess;
import com.cylee.cattributes.registry.ModAttributes;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.pojo.data.gun.BurstData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class ModernKineticGunScriptAPIMixin {
    @Shadow
    private LivingEntity shooter;

    @Shadow
    private ShooterDataHolder dataHolder;

    @Shadow
    private ItemStack itemStack;

    /**
     * Scales the delay between individual shots in a burst by rpm_multiplier.
     */
    @Redirect(
            method = "shootOnce",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tacz/guns/resource/pojo/data/gun/GunData;getBurstShootInterval()J"
            )
    )
    private long cattributes$scaleBurstShotDelay(GunData gunData) {
        long baseInterval = gunData.getBurstShootInterval();
        double rpmMult = MagazineTracker.getEffectiveRpmMultiplier(this.shooter, this.itemStack);
        return Math.max(1L, Math.round(baseInterval / rpmMult));
    }

    /**
     * Scales burst min-interval when queried from Lua gun scripts via getShootInterval().
     */
    @Redirect(
            method = "getShootInterval",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tacz/guns/resource/pojo/data/gun/BurstData;getMinInterval()D"
            )
    )
    private double cattributes$scaleScriptBurstCooldown(BurstData burstData) {
        double rpmMult = MagazineTracker.getEffectiveRpmMultiplier(this.shooter, this.itemStack);
        return burstData.getMinInterval() / rpmMult;
    }

    /**
     * Scales manual-action bolt speed by rpm_multiplier (applies to both default and Lua-scripted bolts).
     */
    @Inject(method = "getBoltTime", at = @At("RETURN"), cancellable = true)
    private void cattributes$scaleBoltTime(CallbackInfoReturnable<Long> cir) {
        long elapsed = cir.getReturnValueJ();
        if (elapsed <= 0L) {
            return;
        }
        double rpmMult = MagazineTracker.getEffectiveRpmMultiplier(this.shooter, this.itemStack);
        if (rpmMult != 1.0D) {
            cir.setReturnValue(Math.round(elapsed * rpmMult));
        }
    }

    /**
     * Scales reload speed using the snapshotted reload_speed_multiplier (applies to both default and Lua-scripted reloads).
     */
    @Inject(method = "getReloadTime", at = @At("RETURN"), cancellable = true)
    private void cattributes$scaleReloadTime(CallbackInfoReturnable<Long> cir) {
        long elapsed = cir.getReturnValueJ();
        if (elapsed <= 0L) {
            return;
        }
        double reloadMult = this.dataHolder instanceof ShooterDataHolderAccess access
                ? access.cattributes$getReloadSpeedSnapshot()
                : ModAttributes.getReloadSpeedMultiplier(this.shooter);
        if (reloadMult != 1.0D) {
            cir.setReturnValue(Math.round(elapsed * reloadMult));
        }
    }
}
