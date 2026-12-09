package com.cylee.cattributes.mixin;

import com.cylee.cattributes.core.ShooterDataHolderAccess;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = ShooterDataHolder.class, remap = false)
public abstract class ShooterDataHolderMixin implements ShooterDataHolderAccess {
    @Unique
    private double cattributes$reloadSpeedSnapshot = 1.0D;

    @Unique
    private int cattributes$ammoBeforeReload = 0;

    @Override
    public double cattributes$getReloadSpeedSnapshot() {
        return this.cattributes$reloadSpeedSnapshot;
    }

    @Override
    public void cattributes$setReloadSpeedSnapshot(double multiplier) {
        this.cattributes$reloadSpeedSnapshot = Math.max(0.1D, multiplier);
    }

    @Override
    public int cattributes$getAmmoBeforeReload() {
        return this.cattributes$ammoBeforeReload;
    }

    @Override
    public void cattributes$setAmmoBeforeReload(int ammo) {
        this.cattributes$ammoBeforeReload = Math.max(0, ammo);
    }
}
