package com.cylee.cattributes.mixin;

import com.cylee.cattributes.core.MagazineTracker;
import com.tacz.guns.api.client.animation.ObjectAnimation;
import com.tacz.guns.api.client.animation.ObjectAnimationRunner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Locale;

@Mixin(value = ObjectAnimationRunner.class, remap = false)
public abstract class ObjectAnimationRunnerMixin {
    @Shadow
    @Final
    private ObjectAnimation animation;

    @Inject(method = "elapsedSinceLastUpdate", at = @At("RETURN"), cancellable = true)
    private void cattributes$scaleAnimationSpeed(CallbackInfoReturnable<Long> cir) {
        long elapsed = cir.getReturnValueJ();
        if (elapsed <= 0L || this.animation == null || this.animation.name == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        String name = this.animation.name.toLowerCase(Locale.ROOT);
        if (name.startsWith("static_")) {
            return;
        }

        double multiplier = 1.0D;
        if (name.contains("reload")) {
            multiplier = MagazineTracker.getEffectiveReloadSpeedForClient(player, player.getMainHandItem());
        } else if (name.contains("bolt") || name.contains("shoot")) {
            multiplier = MagazineTracker.getEffectiveRpmMultiplier(player, player.getMainHandItem());
        }

        if (multiplier != 1.0D) {
            cir.setReturnValue(Math.max(1L, Math.round(elapsed * multiplier)));
        }
    }
}
