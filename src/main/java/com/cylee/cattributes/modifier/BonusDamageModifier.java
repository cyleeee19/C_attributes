package com.cylee.cattributes.modifier;

import com.cylee.cattributes.Cattributes;
import com.cylee.cattributes.api.AttackContext;
import com.cylee.cattributes.api.AttackHitContext;
import com.cylee.cattributes.api.AttackModifier;
import net.minecraft.resources.ResourceLocation;

/**
 * Adds flat bonus damage to an attack.
 */
public record BonusDamageModifier(float bonusDamage) implements AttackModifier {
    public static final ResourceLocation ID = new ResourceLocation(Cattributes.MODID, "bonus_damage");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void onHitPre(AttackContext context, AttackHitContext hit) {
        hit.setDamage(hit.getDamage() + bonusDamage);
    }

    @Override
    public AttackModifier merge(AttackModifier other) {
        if (other instanceof BonusDamageModifier o) {
            return new BonusDamageModifier(this.bonusDamage + o.bonusDamage);
        }
        return other;
    }
}
