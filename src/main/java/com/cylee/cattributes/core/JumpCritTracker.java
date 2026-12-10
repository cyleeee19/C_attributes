package com.cylee.cattributes.core;

import com.cylee.cattributes.registry.ModGameRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages permanent (NBT-persisted) and temporary (timed) per-entity overrides for vanilla jump crits.
 */
public final class JumpCritTracker {
    private static final String TAG_PERMANENT = "cattributes_jump_crits";
    private static final Map<UUID, List<TimedJumpCrit>> TIMED = new ConcurrentHashMap<>();

    private JumpCritTracker() {}

    public static void setPermanent(LivingEntity entity, boolean allowed) {
        if (entity == null || entity.level().isClientSide()) return;
        entity.getPersistentData().putBoolean(TAG_PERMANENT, allowed);
    }

    public static void setTimed(LivingEntity entity, boolean allowed, double durationSeconds, @Nullable String key) {
        if (entity == null || entity.level().isClientSide() || durationSeconds <= 0.0D) return;
        if (!(entity.level() instanceof ServerLevel serverLevel)) return;

        long durationTicks = Math.max(1L, Math.round(durationSeconds * 20.0D));
        long currentTick = serverLevel.getServer().overworld().getGameTime();
        long expiresAtTick = currentTick + durationTicks;

        List<TimedJumpCrit> list = TIMED.computeIfAbsent(entity.getUUID(), id -> new ArrayList<>());
        synchronized (list) {
            if (key != null && !key.isEmpty()) {
                list.removeIf(e -> key.equals(e.key));
            }
            list.add(new TimedJumpCrit(allowed, expiresAtTick, key));
        }
    }

    public static void reset(LivingEntity entity) {
        if (entity == null || entity.level().isClientSide()) return;
        entity.getPersistentData().remove(TAG_PERMANENT);
        TIMED.remove(entity.getUUID());
    }

    public static boolean isAllowed(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.level() instanceof ServerLevel serverLevel) {
            long currentTick = serverLevel.getServer().overworld().getGameTime();
            List<TimedJumpCrit> list = TIMED.get(entity.getUUID());
            if (list != null) {
                synchronized (list) {
                    list.removeIf(e -> currentTick >= e.expiresAtTick);
                    if (!list.isEmpty()) {
                        // Most recently applied active timed override wins
                        return list.get(list.size() - 1).allowed;
                    }
                    TIMED.remove(entity.getUUID());
                }
            }

            CompoundTag data = entity.getPersistentData();
            if (data.contains(TAG_PERMANENT, Tag.TAG_BYTE)) {
                return data.getBoolean(TAG_PERMANENT);
            }
        }
        return ModGameRules.ALLOW_VANILLA_JUMP_CRITS != null
                && entity.level().getGameRules().getBoolean(ModGameRules.ALLOW_VANILLA_JUMP_CRITS);
    }

    public static void tick(long currentTick) {
        if (TIMED.isEmpty()) return;
        Iterator<Map.Entry<UUID, List<TimedJumpCrit>>> mapIt = TIMED.entrySet().iterator();
        while (mapIt.hasNext()) {
            List<TimedJumpCrit> list = mapIt.next().getValue();
            synchronized (list) {
                list.removeIf(e -> currentTick >= e.expiresAtTick);
                if (list.isEmpty()) {
                    mapIt.remove();
                }
            }
        }
    }

    public static void removeTimed(UUID entityId) {
        if (entityId != null) {
            TIMED.remove(entityId);
        }
    }

    public static void clearAll() {
        TIMED.clear();
    }

    private record TimedJumpCrit(boolean allowed, long expiresAtTick, @Nullable String key) {}
}
