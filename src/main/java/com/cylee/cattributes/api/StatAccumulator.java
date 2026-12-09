package com.cylee.cattributes.api;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Accumulates temporary per-attack attribute modifiers using Minecraft's standard
 * {@link AttributeModifier.Operation} semantics (ADDITION, MULTIPLY_BASE, MULTIPLY_TOTAL).
 */
public final class StatAccumulator {
    private double addition = 0.0D;
    private double multiplyBase = 0.0D;
    private double multiplyTotal = 1.0D;

    public void add(double amount, AttributeModifier.Operation operation) {
        switch (operation) {
            case ADDITION -> addition += amount;
            case MULTIPLY_BASE -> multiplyBase += amount;
            case MULTIPLY_TOTAL -> multiplyTotal *= (1.0D + amount);
        }
    }

    public void mergeFrom(StatAccumulator other) {
        this.addition += other.addition;
        this.multiplyBase += other.multiplyBase;
        this.multiplyTotal *= other.multiplyTotal;
    }

    public double apply(double baseValue) {
        double v = baseValue + addition;
        v += v * multiplyBase;
        return v * multiplyTotal;
    }
}
