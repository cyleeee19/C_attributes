package com.cylee.cattributes.modifier;

import com.cylee.cattributes.Cattributes;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackDataKey;
import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.registry.ModAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Convenience modifier for queueing a hit with increased or exact (set) lifesteal
 * and an independent lifesteal HP cap (tracked per-attack, independent of the entity's normal 20-tick cap window).
 */
public record LifestealOverrideModifier(
        double lifestealAmount,
        boolean replaceLifesteal,
        double independentCap
) implements AttackModifier {
    public static final ResourceLocation ID = new ResourceLocation(Cattributes.MODID, "lifesteal_override");

    /**
     * Queues a hit that ADDS {@code bonusLifesteal} to the attacker's lifesteal and uses an independent cap.
     */
    public static LifestealOverrideModifier bonus(double bonusLifesteal, double independentCap) {
        return new LifestealOverrideModifier(bonusLifesteal, false, independentCap);
    }

    /**
     * Queues a hit that SETS the attack's lifesteal to {@code exactLifesteal} and uses an independent cap.
     */
    public static LifestealOverrideModifier exact(double exactLifesteal, double independentCap) {
        return new LifestealOverrideModifier(exactLifesteal, true, independentCap);
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void onAttackPrepare(AttackContext context) {
        if (replaceLifesteal) {
            context.setStatOverride(ModAttributes.LIFESTEAL.get(), lifestealAmount);
        } else {
            context.addStatModifier(ModAttributes.LIFESTEAL.get(), lifestealAmount, AttributeModifier.Operation.ADDITION);
        }
        context.setData(AttackDataKey.LIFESTEAL_INDEPENDENT_CAP, (float) Math.max(0.0D, independentCap));
    }
}
