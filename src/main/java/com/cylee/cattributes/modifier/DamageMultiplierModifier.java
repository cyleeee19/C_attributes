package com.cylee.cattributes.modifier;

import com.cylee.cattributes.Cattributes;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackModifier;
import net.minecraft.resources.ResourceLocation;

/**
 * Built-in modifier attached to every attack after attribute computation.
 * Scales damage by the combined universal * (gun or melee) damage multiplier.
 */
public record DamageMultiplierModifier(float multiplier) implements AttackModifier {
    public static final ResourceLocation ID = new ResourceLocation(Cattributes.MODID, "damage_multiplier");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void onHitPre(AttackContext context, AttackHitContext hit) {
        if (multiplier != 1.0F) {
            hit.setDamage(hit.getDamage() * multiplier);
        }
    }
}
