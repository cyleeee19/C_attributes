package com.cylee.cattributes.modifier;

import com.cylee.cattributes.Cattributes;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackModifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Objects;

/**
 * Generic stat modifier that applies an {@link AttributeModifier.Operation}
 * (ADDITION, MULTIPLY_BASE, or MULTIPLY_TOTAL) to any Minecraft {@link Attribute}
 * for the duration of a single attack.
 */
public record AttributeAttackModifier(
        Attribute attribute,
        double amount,
        AttributeModifier.Operation operation
) implements AttackModifier {
    public static final ResourceLocation ID = new ResourceLocation(Cattributes.MODID, "attribute_modifier");

    public AttributeAttackModifier {
        Objects.requireNonNull(attribute, "attribute");
        Objects.requireNonNull(operation, "operation");
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void onAttackPrepare(AttackContext context) {
        context.addStatModifier(attribute, amount, operation);
    }
}
