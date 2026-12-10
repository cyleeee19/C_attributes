package com.cylee.cattributes.api;

import com.cylee.cattributes.modifier.AttributeAttackModifier;
import com.cylee.cattributes.modifier.AttributeOverrideModifier;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Holds all state for a single gun shot (1..N bullets) or melee attack.
 */
public final class AttackContext {
    private final UUID attackId = UUID.randomUUID();
    private final AttackType attackType;
    private final UUID attackerId;
    @Nullable
    private final LivingEntity attacker;
    private final ItemStack weaponStack;
    @Nullable
    private final ResourceLocation gunId;
    private final long createdTick;

    private final Map<ResourceLocation, AttackModifier> modifiers = new LinkedHashMap<>();
    private final List<AttackModifier> statAttackModifiers = new ArrayList<>();
    private final Map<Attribute, StatAccumulator> statAccumulators = new HashMap<>();
    private final Map<AttackDataKey<?>, Object> data = new HashMap<>();

    private final Set<UUID> activeBullets = new HashSet<>();
    private final Set<UUID> hitTargets = new HashSet<>();
    private int spawnedBulletCount = 0;
    private int hitCount = 0;
    private float independentLifestealHealed = 0.0F;
    private boolean globalStreakUpdated = false;
    private boolean critEventPosted = false;

    public AttackContext(
            AttackType attackType,
            @Nullable LivingEntity attacker,
            UUID attackerId,
            ItemStack weaponStack,
            @Nullable ResourceLocation gunId,
            long createdTick,
            Collection<AttackModifier> initialModifiers
    ) {
        this.attackType = attackType;
        this.attacker = attacker;
        this.attackerId = attackerId;
        this.weaponStack = weaponStack.copy();
        this.gunId = gunId;
        this.createdTick = createdTick;
        for (AttackModifier modifier : initialModifiers) {
            addModifier(modifier);
        }
    }

    public UUID getAttackId() {
        return attackId;
    }

    public AttackType getAttackType() {
        return attackType;
    }

    public UUID getAttackerId() {
        return attackerId;
    }

    @Nullable
    public LivingEntity getAttacker() {
        return attacker;
    }

    public ItemStack getWeaponStack() {
        return weaponStack;
    }

    @Nullable
    public ResourceLocation getGunId() {
        return gunId;
    }

    public long getCreatedTick() {
        return createdTick;
    }

    public void addModifier(AttackModifier modifier) {
        if (modifier instanceof AttributeAttackModifier || modifier instanceof AttributeOverrideModifier) {
            statAttackModifiers.add(modifier);
        } else {
            modifiers.merge(modifier.getId(), modifier, AttackModifier::merge);
        }
    }

    public Collection<AttackModifier> getModifiers() {
        return Collections.unmodifiableCollection(getModifiersSnapshot());
    }

    public List<AttackModifier> getModifiersSnapshot() {
        List<AttackModifier> all = new ArrayList<>(statAttackModifiers.size() + modifiers.size());
        all.addAll(statAttackModifiers);
        all.addAll(modifiers.values());
        return all;
    }

    public void addStatModifier(Attribute attribute, double amount, AttributeModifier.Operation operation) {
        statAccumulators.computeIfAbsent(attribute, a -> new StatAccumulator()).add(amount, operation);
    }

    public void setStatOverride(Attribute attribute, double value) {
        statAccumulators.computeIfAbsent(attribute, a -> new StatAccumulator()).setOverride(value);
    }

    public float getIndependentLifestealHealed() {
        return independentLifestealHealed;
    }

    public void addIndependentLifestealHealed(float amount) {
        this.independentLifestealHealed += Math.max(0.0F, amount);
    }

    /**
     * Computes the effective value of {@code attribute} for this attack by taking the attacker's
     * current attribute value as the base and applying all queued per-attack stat modifiers
     * (ADDITION, MULTIPLY_BASE, MULTIPLY_TOTAL), then sanitizing to the attribute's valid range.
     */
    public double getStatValue(Attribute attribute) {
        double base = attribute.getDefaultValue();
        if (attacker != null && attacker.getAttributes().hasAttribute(attribute)) {
            base = attacker.getAttributeValue(attribute);
        }
        StatAccumulator accumulator = statAccumulators.get(attribute);
        double value = accumulator != null ? accumulator.apply(base) : base;
        return attribute.sanitizeValue(value);
    }

    public Optional<AttackModifier> getModifier(ResourceLocation id) {
        return Optional.ofNullable(modifiers.get(id));
    }

    public <T> void setData(AttackDataKey<T> key, T value) {
        if (value == null) {
            data.remove(key);
        } else {
            data.put(key, key.getType().cast(value));
        }
    }

    public <T> Optional<T> getData(AttackDataKey<T> key) {
        Object val = data.get(key);
        if (val == null) {
            return Optional.empty();
        }
        return Optional.of(key.getType().cast(val));
    }

    public boolean isCrit() {
        return getData(AttackDataKey.IS_CRIT).orElse(false);
    }

    public float getCritDamage() {
        return getData(AttackDataKey.CRIT_DAMAGE).orElse(1.5F);
    }

    public float getDamageMultiplier() {
        return getData(AttackDataKey.DAMAGE_MULTIPLIER).orElse(1.0F);
    }

    public AttackStreakSnapshot getStreaks() {
        return getData(AttackDataKey.STREAKS).orElse(AttackStreakSnapshot.EMPTY);
    }

    public void registerBullet(EntityKineticBullet bullet) {
        if (activeBullets.add(bullet.getUUID())) {
            spawnedBulletCount++;
        }
    }

    public boolean unregisterBullet(UUID bulletId) {
        return activeBullets.remove(bulletId);
    }

    public boolean hasActiveBullets() {
        return !activeBullets.isEmpty();
    }

    public int getSpawnedBulletCount() {
        return spawnedBulletCount;
    }

    public void markHit() {
        hitCount++;
    }

    public int getHitCount() {
        return hitCount;
    }

    public boolean hasHitAnyEntity() {
        return hitCount > 0;
    }

    public boolean markGlobalStreakUpdated() {
        if (globalStreakUpdated) {
            return false;
        }
        globalStreakUpdated = true;
        return true;
    }

    public boolean markTargetHit(UUID targetId) {
        return hitTargets.add(targetId);
    }

    public boolean markCritEventPosted() {
        if (critEventPosted) {
            return false;
        }
        critEventPosted = true;
        return true;
    }
}
