package com.cylee.cattributes.api.mag;

import com.cylee.cattributes.api.AttackModifier;

import java.util.Objects;

/**
 * Pairs an {@link AttackModifier} with a {@link MagCondition} to apply conditionally
 * across a gun's magazine.
 */
public record MagazineModifier(AttackModifier modifier, MagCondition condition) {
    public MagazineModifier {
        Objects.requireNonNull(modifier, "modifier");
        Objects.requireNonNull(condition, "condition");
    }

    public static MagazineModifier always(AttackModifier modifier) {
        return new MagazineModifier(modifier, MagCondition.always());
    }
}
