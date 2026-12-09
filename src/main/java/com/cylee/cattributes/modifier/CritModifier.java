package com.cylee.cattributes.modifier;

import com.cylee.cattributes.Cattributes;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackModifier;
import org.joml.Vector3f;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Built-in modifier attached to every attack after crit rolling.
 * Applies crit damage multiplier, plays the crit sound for the attacking player,
 * and spawns crit particles on the target.
 */
public record CritModifier(boolean isCrit, float critDamage) implements AttackModifier {
    public static final ResourceLocation ID = new ResourceLocation(Cattributes.MODID, "crit");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void onHitPre(AttackContext context, AttackHitContext hit) {
        if (!isCrit) {
            return;
        }
        hit.setDamage(hit.getDamage() * critDamage);

//        Entity target = hit.getTarget();
//        if (target != null && target.level() instanceof ServerLevel serverLevel) {
//            serverLevel.sendParticles(
//                    ParticleTypes.CRIT,
//                    target.getX(),
//                    target.getY() + target.getBbHeight() * 0.5D,
//                    target.getZ(),
//                    12,
//                    target.getBbWidth() * 0.4D,
//                    target.getBbHeight() * 0.3D,
//                    target.getBbWidth() * 0.4D,
//                    0.15D
//            );
//        }


        Entity target = hit.getTarget();
        if (target != null && target.level() instanceof ServerLevel serverLevel) {
            double x = target.getX();
            double y = target.getY() + target.getBbHeight() * 0.55D;
            double z = target.getZ();

            double spreadX = Math.max(0.35D, target.getBbWidth() * 0.55D);
            double spreadY = Math.max(0.35D, target.getBbHeight() * 0.4D);
            double spreadZ = Math.max(0.35D, target.getBbWidth() * 0.55D);

            // Scale particle count slightly for larger targets while keeping a rich baseline
            double sizeScale = Math.min(2.0D, Math.max(1.0D, (target.getBbWidth() * target.getBbHeight()) * 0.65D));

            // 1. Vibrant gold/amber dust burst
            DustParticleOptions goldDust = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.12F), 1.35F);
            serverLevel.sendParticles(goldDust, x, y, z, (int) (4 * sizeScale), spreadX, spreadY, spreadZ, 0.05D);

//            // 2. Crimson/magenta accent dust for contrast
//            DustParticleOptions crimsonDust = new DustParticleOptions(new Vector3f(1.0F, 0.18F, 0.35F), 1.2F);
//            serverLevel.sendParticles(crimsonDust, x, y, z, (int) (3 * sizeScale), spreadX, spreadY, spreadZ, 0.05D);
//
//            // 3. Cyan/electric sparks for a high-contrast pop
//            DustParticleOptions cyanDust = new DustParticleOptions(new Vector3f(0.15F, 0.92F, 1.0F), 1.1F);
//            serverLevel.sendParticles(cyanDust, x, y, z, (int) (2 * sizeScale), spreadX * 0.85D, spreadY * 0.85D, spreadZ * 0.85D, 0.04D);

            // 4. Crisp white/bright streaks shooting outward
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z, (int) (1 * sizeScale), spreadX * 0.5D, spreadY * 0.5D, spreadZ * 0.5D, 0.22D);

            // 5. Sparkling firework/crit accents
            serverLevel.sendParticles(ParticleTypes.FIREWORK, x, y, z, (int) (1 * sizeScale), spreadX * 0.4D, spreadY * 0.4D, spreadZ * 0.4D, 0.18D);
            serverLevel.sendParticles(ParticleTypes.CRIT, x, y, z, (int) (1 * sizeScale), spreadX * 0.6D, spreadY * 0.6D, spreadZ * 0.6D, 0.25D);
        }

        // Play the crit sound once per attack (prevents ear-splitting stacking on multi-pellet shotguns)
        if (context.getHitCount() <= 1 && hit.getAttacker() instanceof ServerPlayer player) {
            player.playNotifySound(SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
