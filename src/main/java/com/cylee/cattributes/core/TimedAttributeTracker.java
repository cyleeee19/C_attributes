package com.cylee.cattributes.core;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks temporary transient {@link AttributeModifier}s and automatically removes them when their duration expires.
 */
public final class TimedAttributeTracker {
    private static final Map<UUID, List<TimedEntry>> ENTRIES_BY_ENTITY = new ConcurrentHashMap<>();

    private TimedAttributeTracker() {}

    public static boolean apply(
            LivingEntity entity,
            Attribute attribute,
            double amount,
            AttributeModifier.Operation operation,
            double durationSeconds,
            @Nullable String key
    ) {
        if (entity == null || entity.level().isClientSide() || attribute == null || operation == null || durationSeconds <= 0.0D) {
            return false;
        }
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return false;
        }

        long durationTicks = Math.max(1L, Math.round(durationSeconds * 20.0D));
        long currentTick = serverLevel.getServer().overworld().getGameTime();
        long expiresAtTick = currentTick + durationTicks;

        List<TimedEntry> list = ENTRIES_BY_ENTITY.computeIfAbsent(entity.getUUID(), id -> new ArrayList<>());
        synchronized (list) {
            // If a refresh key is provided, replace any existing timed modifier with the same key
            if (key != null && !key.isEmpty()) {
                Iterator<TimedEntry> it = list.iterator();
                while (it.hasNext()) {
                    TimedEntry existing = it.next();
                    if (key.equals(existing.key)) {
                        AttributeInstance oldInst = entity.getAttribute(existing.attribute);
                        if (oldInst != null) {
                            oldInst.removeModifier(existing.modifierUuid);
                        }
                        it.remove();
                    }
                }
            }

            UUID modifierUuid = UUID.randomUUID();
            String name = key != null && !key.isEmpty()
                    ? "cattributes:timed_" + key
                    : "cattributes:timed_" + modifierUuid;
            instance.addTransientModifier(new AttributeModifier(modifierUuid, name, amount, operation));
            list.add(new TimedEntry(entity.getUUID(), attribute, modifierUuid, expiresAtTick, key));
        }
        return true;
    }

    public static void tick(MinecraftServer server, long currentTick) {
        if (ENTRIES_BY_ENTITY.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, List<TimedEntry>>> mapIt = ENTRIES_BY_ENTITY.entrySet().iterator();
        while (mapIt.hasNext()) {
            Map.Entry<UUID, List<TimedEntry>> mapEntry = mapIt.next();
            UUID entityId = mapEntry.getKey();
            List<TimedEntry> list = mapEntry.getValue();

            synchronized (list) {
                LivingEntity cachedEntity = null;
                boolean searchedEntity = false;

                Iterator<TimedEntry> it = list.iterator();
                while (it.hasNext()) {
                    TimedEntry entry = it.next();
                    if (currentTick >= entry.expiresAtTick) {
                        if (!searchedEntity) {
                            cachedEntity = findLivingEntity(server, entityId);
                            searchedEntity = true;
                        }
                        if (cachedEntity != null) {
                            AttributeInstance inst = cachedEntity.getAttribute(entry.attribute);
                            if (inst != null) {
                                inst.removeModifier(entry.modifierUuid);
                            }
                        }
                        it.remove();
                    }
                }
                if (list.isEmpty()) {
                    mapIt.remove();
                }
            }
        }
    }

    public static void clearEntity(LivingEntity entity) {
        List<TimedEntry> list = ENTRIES_BY_ENTITY.remove(entity.getUUID());
        if (list == null) return;
        synchronized (list) {
            for (TimedEntry entry : list) {
                AttributeInstance inst = entity.getAttribute(entry.attribute);
                if (inst != null) {
                    inst.removeModifier(entry.modifierUuid);
                }
            }
        }
    }

    public static void removeEntityRecords(UUID entityId) {
        ENTRIES_BY_ENTITY.remove(entityId);
    }

    public static void clearAll() {
        ENTRIES_BY_ENTITY.clear();
    }

    @Nullable
    private static LivingEntity findLivingEntity(MinecraftServer server, UUID entityId) {
        LivingEntity player = server.getPlayerList().getPlayer(entityId);
        if (player != null) {
            return player;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(entityId);
            if (entity instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }

    private record TimedEntry(
            UUID entityId,
            Attribute attribute,
            UUID modifierUuid,
            long expiresAtTick,
            @Nullable String key
    ) {}
}
