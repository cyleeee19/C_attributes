package com.cylee.cattributes.mixin;

import com.cylee.cattributes.core.MagazineTracker;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GunData.class, remap = false)
public abstract class GunDataMixin {
    @Inject(method = "getShootInterval", at = @At("RETURN"), cancellable = true)
    private void cattributes$scaleShootInterval(
            LivingEntity shooter,
            FireMode fireMode,
            ItemStack gunStack,
            CallbackInfoReturnable<Long> cir
    ) {
        double rpmMult = MagazineTracker.getEffectiveRpmMultiplier(shooter, gunStack);
        if (rpmMult != 1.0D) {
            long original = cir.getReturnValueJ();
            long scaled = Math.max(1L, Math.round(original / rpmMult));
            cir.setReturnValue(scaled);
        }
    }
}
