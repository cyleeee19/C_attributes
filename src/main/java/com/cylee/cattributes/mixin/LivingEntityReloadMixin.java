package com.cylee.cattributes.mixin;

import com.cylee.cattributes.core.MagazineTracker;
import com.cylee.cattributes.core.ShooterDataHolderAccess;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.entity.shooter.LivingEntityReload;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntityReload.class, remap = false)
public abstract class LivingEntityReloadMixin {
    @Shadow
    @Final
    private ShooterDataHolder data;

    @Shadow
    @Final
    private LivingEntity shooter;

    @Unique
    private boolean cattributes$wasReloading = false;

    @Inject(method = "reload", at = @At("TAIL"))
    private void cattributes$onReloadStart(CallbackInfo ci) {
        if (this.data.reloadTimestamp != -1 && this.data instanceof ShooterDataHolderAccess access) {
            ItemStack gunStack = this.data.currentGunItem != null ? this.data.currentGunItem.get() : this.shooter.getMainHandItem();
            access.cattributes$setAmmoBeforeReload(MagazineTracker.getRemainingAmmo(gunStack));
            double effectiveReloadSpeed = MagazineTracker.onReloadStarted(this.shooter, gunStack);
            access.cattributes$setReloadSpeedSnapshot(effectiveReloadSpeed);
        }
    }

    @Inject(method = "tickReloadState", at = @At("HEAD"))
    private void cattributes$captureReloadState(CallbackInfoReturnable<ReloadState> cir) {
        this.cattributes$wasReloading = this.data.reloadStateType.isReloading();
    }

    @Inject(method = "tickReloadState", at = @At("TAIL"))
    private void cattributes$onReloadEnd(CallbackInfoReturnable<ReloadState> cir) {
        if (this.cattributes$wasReloading && !this.data.reloadStateType.isReloading()) {
            ItemStack gunStack = this.data.currentGunItem != null ? this.data.currentGunItem.get() : this.shooter.getMainHandItem();
            int currentAmmo = MagazineTracker.getRemainingAmmo(gunStack);
            int beforeAmmo = this.data instanceof ShooterDataHolderAccess access ? access.cattributes$getAmmoBeforeReload() : 0;
            MagazineTracker.onReloadEnded(this.shooter, gunStack, currentAmmo > beforeAmmo, currentAmmo);
        }
        this.cattributes$wasReloading = false;
    }
}
