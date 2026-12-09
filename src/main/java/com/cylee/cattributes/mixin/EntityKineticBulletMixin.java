package com.cylee.cattributes.mixin;

import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.core.BulletContextAccess;
import com.tacz.guns.entity.EntityKineticBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import javax.annotation.Nullable;

@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class EntityKineticBulletMixin implements BulletContextAccess {
    @Unique
    @Nullable
    private AttackContext cattributes$attackContext;

    @Override
    @Nullable
    public AttackContext cattributes$getAttackContext() {
        return this.cattributes$attackContext;
    }

    @Override
    public void cattributes$setAttackContext(@Nullable AttackContext context) {
        this.cattributes$attackContext = context;
    }
}
