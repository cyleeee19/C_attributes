package com.cylee.cattributes.registry;

import net.minecraft.world.level.GameRules;

public final class ModGameRules {
    public static GameRules.Key<GameRules.BooleanValue> ALLOW_VANILLA_JUMP_CRITS;

    private ModGameRules() {}

    public static void register() {
        ALLOW_VANILLA_JUMP_CRITS = GameRules.register(
                "allowVanillaJumpCrits",
                GameRules.Category.PLAYER,
                GameRules.BooleanValue.create(false)
        );
    }
}
