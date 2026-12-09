package com.cylee.cattributes.api.mag;

import net.minecraft.nbt.CompoundTag;

/**
 * Condition evaluated against a gun's current magazine state.
 * Built-in conditions are NBT-serializable so client and server stay in sync automatically.
 */
public interface MagCondition {
    boolean test(int loadedMagSize, int shotsFiredInMag, int remainingAmmo);

    /**
     * Optional NBT serialization for client-server sync (returns null for non-serializable custom predicates).
     */
    default CompoundTag toNbt() {
        return null;
    }

    static MagCondition always() {
        return Always.INSTANCE;
    }

    static MagCondition firstPercent(double percent) {
        return new FirstPercent(percent);
    }

    static MagCondition lastPercent(double percent) {
        return new LastPercent(percent);
    }

    static MagCondition firstNRounds(int count) {
        return new FirstNRounds(count);
    }

    static MagCondition lastNRounds(int count) {
        return new LastNRounds(count);
    }

    static MagCondition fromNbt(CompoundTag tag) {
        if (tag == null) {
            return Always.INSTANCE;
        }
        String type = tag.getString("type");
        return switch (type) {
            case "first_percent" -> new FirstPercent(tag.getDouble("value"));
            case "last_percent" -> new LastPercent(tag.getDouble("value"));
            case "first_n" -> new FirstNRounds(tag.getInt("value"));
            case "last_n" -> new LastNRounds(tag.getInt("value"));
            default -> Always.INSTANCE;
        };
    }

    final class Always implements MagCondition {
        public static final Always INSTANCE = new Always();

        private Always() {}

        @Override
        public boolean test(int loadedMagSize, int shotsFiredInMag, int remainingAmmo) {
            return true;
        }

        @Override
        public CompoundTag toNbt() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", "always");
            return tag;
        }
    }

    record FirstPercent(double percent) implements MagCondition {
        @Override
        public boolean test(int loadedMagSize, int shotsFiredInMag, int remainingAmmo) {
            if (loadedMagSize <= 0 || percent <= 0.0D) {
                return false;
            }
            int threshold = (int) Math.ceil(loadedMagSize * percent);
            return shotsFiredInMag < threshold;
        }

        @Override
        public CompoundTag toNbt() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", "first_percent");
            tag.putDouble("value", percent);
            return tag;
        }
    }

    record LastPercent(double percent) implements MagCondition {
        @Override
        public boolean test(int loadedMagSize, int shotsFiredInMag, int remainingAmmo) {
            if (loadedMagSize <= 0 || percent <= 0.0D) {
                return false;
            }
            int threshold = (int) Math.ceil(loadedMagSize * percent);
            return remainingAmmo > 0 && remainingAmmo <= threshold;
        }

        @Override
        public CompoundTag toNbt() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", "last_percent");
            tag.putDouble("value", percent);
            return tag;
        }
    }

    record FirstNRounds(int count) implements MagCondition {
        @Override
        public boolean test(int loadedMagSize, int shotsFiredInMag, int remainingAmmo) {
            return count > 0 && shotsFiredInMag < count;
        }

        @Override
        public CompoundTag toNbt() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", "first_n");
            tag.putInt("value", count);
            return tag;
        }
    }

    record LastNRounds(int count) implements MagCondition {
        @Override
        public boolean test(int loadedMagSize, int shotsFiredInMag, int remainingAmmo) {
            return count > 0 && remainingAmmo > 0 && remainingAmmo <= count;
        }

        @Override
        public CompoundTag toNbt() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", "last_n");
            tag.putInt("value", count);
            return tag;
        }
    }
}
