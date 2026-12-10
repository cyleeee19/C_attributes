package com.cylee.cattributes.api;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import javax.annotation.Nullable;

/**
 * Accumulates temporary per-attack attribute modifiers using Minecraft's standard
 * {@link AttributeModifier.Operation} semantics (ADDITION, MULTIPLY_BASE, MULTIPLY_TOTAL),
 * plus an optional base override value.
 */
public final class StatAccumulator {
    @Nullable
    private Double overrideBase = null;
    private double addition = 0.0D;
    private double multiplyBase = 0.0D;
    private double multiplyTotal = 1.0D;

    public void setOverride(double value) {
        this.overrideBase = value;
    }

    public boolean hasOverride() {
        return this.overrideBase != null;
    }

    public void add(double amount, AttributeModifier.Operation operation) {
        switch (operation) {
            case ADDITION -> addition += amount;
            case MULTIPLY_BASE -> multiplyBase += amount;
            case MULTIPLY_TOTAL -> multiplyTotal *= (1.0D + amount);
        }
    }

    public void mergeFrom(StatAccumulator other) {
        if (other.overrideBase != null) {
            this.overrideBase = other.overrideBase;
        }
        this.addition += other.addition;
        this.multiplyBase += other.multiplyBase;
        this.multiplyTotal *= other.multiplyTotal;
    }

    public double apply(double baseValue) {
        double start = overrideBase != null ? overrideBase : baseValue;
        double v = start + addition;
        v += v * multiplyBase;
        return v * multiplyTotal;
    }
}
