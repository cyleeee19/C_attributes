package com.cylee.cattributes.mixin;

import com.cylee.cattributes.core.MagazineTracker;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.shooter.LivingEntityShoot;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = LivingEntityShoot.class, remap = false)
public abstract class LivingEntityShootMixin {
    @Shadow
    @Final
    private LivingEntity shooter;

    @Shadow
    @Final
    private ShooterDataHolder data;

    @Inject(method = "getShootCoolDown(J)J", at = @At("HEAD"), cancellable = true)
    private void cattributes$scaleBurstCooldown(long timestamp, CallbackInfoReturnable<Long> cir) {
        if (this.data.currentGunItem == null) {
            return;
        }
        ItemStack currentGunItem = this.data.currentGunItem.get();
        if (!(currentGunItem.getItem() instanceof IGun iGun)) {
            return;
        }
        if (iGun.getFireMode(currentGunItem) != FireMode.BURST) {
            return;
        }
        double rpmMult = MagazineTracker.getEffectiveRpmMultiplier(this.shooter, currentGunItem);
        if (rpmMult == 1.0D) {
            return;
        }
        ResourceLocation gunId = iGun.getGunId(currentGunItem);
        Optional<CommonGunIndex> gunIndex = TimelessAPI.getCommonGunIndex(gunId);
        long interval = timestamp - this.data.shootTimestamp;
        long result = gunIndex.map(index -> {
            long minIntervalMs = Math.max(1L, Math.round((index.getGunData().getBurstData().getMinInterval() * 1000.0D) / rpmMult));
            long coolDown = minIntervalMs - interval - 5L;
            return Math.max(coolDown, 0L);
        }).orElse(-1L);
        cir.setReturnValue(result);
    }
}
