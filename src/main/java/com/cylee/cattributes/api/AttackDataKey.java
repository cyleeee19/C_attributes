package com.cylee.cattributes.api;

import com.cylee.cattributes.Cattributes;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public final class AttackDataKey<T> {
    public static final AttackDataKey<Boolean> IS_CRIT =
            of(new ResourceLocation(Cattributes.MODID, "is_crit"), Boolean.class);
    public static final AttackDataKey<Float> CRIT_DAMAGE =
            of(new ResourceLocation(Cattributes.MODID, "crit_damage"), Float.class);
    public static final AttackDataKey<Float> DAMAGE_MULTIPLIER =
            of(new ResourceLocation(Cattributes.MODID, "damage_multiplier"), Float.class);
    public static final AttackDataKey<AttackStreakSnapshot> STREAKS =
            of(new ResourceLocation(Cattributes.MODID, "streaks"), AttackStreakSnapshot.class);
    public static final AttackDataKey<Float> LIFESTEAL_INDEPENDENT_CAP =
            of(new ResourceLocation(Cattributes.MODID, "lifesteal_independent_cap"), Float.class);

    private final ResourceLocation id;
    private final Class<T> type;

    private AttackDataKey(ResourceLocation id, Class<T> type) {
        this.id = Objects.requireNonNull(id, "id");
        this.type = Objects.requireNonNull(type, "type");
    }

    public static <T> AttackDataKey<T> of(ResourceLocation id, Class<T> type) {
        return new AttackDataKey<>(id, type);
    }

    public ResourceLocation getId() {
        return id;
    }

    public Class<T> getType() {
        return type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AttackDataKey<?> that)) return false;
        return id.equals(that.id) && type.equals(that.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type);
    }

    @Override
    public String toString() {
        return "AttackDataKey[" + id + " (" + type.getSimpleName() + ")]";
    }
}
