package com.cylee.cattributes.api;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.GunDamageSourcePart;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Unified hit wrapper passed to {@link AttackModifier#onHitPre} and {@link AttackModifier#onHitPost}
 * for both TaCZ gun hits and melee hits.
 */
public final class AttackHitContext {
    private final AttackType attackType;
    @Nullable
    private final LivingEntity attacker;
    @Nullable
    private final Entity target;
    @Nullable
    private final DamageSource damageSource;
    @Nullable
    private final EntityKineticBullet bullet;
    private final boolean headshot;
    private final Supplier<Float> damageGetter;
    @Nullable
    private final Consumer<Float> damageSetter;

    private AttackHitContext(
            AttackType attackType,
            @Nullable LivingEntity attacker,
            @Nullable Entity target,
            @Nullable DamageSource damageSource,
            @Nullable EntityKineticBullet bullet,
            boolean headshot,
            Supplier<Float> damageGetter,
            @Nullable Consumer<Float> damageSetter
    ) {
        this.attackType = attackType;
        this.attacker = attacker;
        this.target = target;
        this.damageSource = damageSource;
        this.bullet = bullet;
        this.headshot = headshot;
        this.damageGetter = damageGetter;
        this.damageSetter = damageSetter;
    }

    public static AttackHitContext fromGunPre(EntityHurtByGunEvent.Pre event) {
        EntityKineticBullet bullet = event.getBullet() instanceof EntityKineticBullet b ? b : null;
        return new AttackHitContext(
                AttackType.GUN,
                event.getAttacker(),
                event.getHurtEntity(),
                event.getDamageSource(GunDamageSourcePart.NON_ARMOR_PIERCING),
                bullet,
                event.isHeadShot(),
                event::getBaseAmount,
                event::setBaseAmount
        );
    }

    public static AttackHitContext fromGunPost(EntityHurtByGunEvent.Post event) {
        EntityKineticBullet bullet = event.getBullet() instanceof EntityKineticBullet b ? b : null;
        return new AttackHitContext(
                AttackType.GUN,
                event.getAttacker(),
                event.getHurtEntity(),
                event.getDamageSource(GunDamageSourcePart.NON_ARMOR_PIERCING),
                bullet,
                event.isHeadShot(),
                event::getBaseAmount,
                null
        );
    }

    public static AttackHitContext fromMeleePre(LivingHurtEvent event, LivingEntity attacker) {
        return new AttackHitContext(
                AttackType.MELEE,
                attacker,
                event.getEntity(),
                event.getSource(),
                null,
                false,
                event::getAmount,
                event::setAmount
        );
    }

    public static AttackHitContext fromMeleePost(LivingDamageEvent event, LivingEntity attacker) {
        return new AttackHitContext(
                AttackType.MELEE,
                attacker,
                event.getEntity(),
                event.getSource(),
                null,
                false,
                event::getAmount,
                event::setAmount
        );
    }

    public AttackType getAttackType() {
        return attackType;
    }

    @Nullable
    public LivingEntity getAttacker() {
        return attacker;
    }

    @Nullable
    public Entity getTarget() {
        return target;
    }

    @Nullable
    public DamageSource getDamageSource() {
        return damageSource;
    }

    public Optional<EntityKineticBullet> getBullet() {
        return Optional.ofNullable(bullet);
    }

    public boolean isHeadshot() {
        return headshot;
    }

    public float getDamage() {
        return damageGetter.get();
    }

    public void setDamage(float damage) {
        if (damageSetter != null) {
            damageSetter.accept(damage);
        }
    }
}
