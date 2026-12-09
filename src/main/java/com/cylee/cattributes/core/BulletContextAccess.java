package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackContext;

import javax.annotation.Nullable;

public interface BulletContextAccess {
    @Nullable
    AttackContext cattributes$getAttackContext();

    void cattributes$setAttackContext(@Nullable AttackContext context);
}
