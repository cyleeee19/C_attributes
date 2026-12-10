package com.cylee.cattributes.modifier;

import com.cylee.cattributes.Cattributes;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackDataKey;
import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.registry.ModAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;

import java.util.Objects;

/**
 * Overrides the base value of any Minecraft {@link Attribute} for a single attack.
 * If targeting {@link ModAttributes#LIFESTEAL_CAP}, also marks the attack's lifesteal cap as
 * an independent per-attack cap (bypassing the entity's normal 20-tick lifesteal window).
 */
public record AttributeOverrideModifier(Attribute attribute, double value) implements AttackModifier {
    public static final ResourceLocation ID = new ResourceLocation(Cattributes.MODID, "attribute_override");

    public AttributeOverrideModifier {
        Objects.requireNonNull(attribute, "attribute");
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void onAttackPrepare(AttackContext context) {
        context.setStatOverride(attribute, value);
        if (attribute.equals(ModAttributes.LIFESTEAL_CAP.get())) {
            context.setData(AttackDataKey.LIFESTEAL_INDEPENDENT_CAP, (float) Math.max(0.0D, value));
        }
    }
}
