package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.modifier.AttributeAttackModifier;
import com.cylee.cattributes.modifier.AttributeOverrideModifier;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModifierBucket {
    private final Map<ResourceLocation, AttackModifier> keyedModifiers = new LinkedHashMap<>();
    private final List<AttackModifier> statModifiers = new ArrayList<>();

    public void add(AttackModifier modifier) {
        if (modifier instanceof AttributeAttackModifier || modifier instanceof AttributeOverrideModifier) {
            statModifiers.add(modifier);
        } else {
            keyedModifiers.merge(modifier.getId(), modifier, AttackModifier::merge);
        }
    }

    public void mergeFrom(ModifierBucket other) {
        for (AttackModifier modifier : other.keyedModifiers.values()) {
            keyedModifiers.merge(modifier.getId(), modifier, AttackModifier::merge);
        }
        statModifiers.addAll(other.statModifiers);
    }

    public boolean isEmpty() {
        return keyedModifiers.isEmpty() && statModifiers.isEmpty();
    }

    public Collection<AttackModifier> values() {
        List<AttackModifier> all = new ArrayList<>(statModifiers.size() + keyedModifiers.size());
        all.addAll(statModifiers);
        all.addAll(keyedModifiers.values());
        return all;
    }
}
