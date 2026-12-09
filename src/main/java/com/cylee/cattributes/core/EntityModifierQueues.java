package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackChannel;
import com.cylee.cattributes.api.AttackModifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages per-entity 3-channel FIFO modifier queues (GUN, MELEE, UNIVERSAL).
 */
public final class EntityModifierQueues {
    private static final Map<UUID, ChannelQueues> QUEUES = new ConcurrentHashMap<>();

    private EntityModifierQueues() {}

    public static void queueAtOffset(UUID entityId, AttackChannel channel, int offset, AttackModifier modifier) {
        if (offset < 0 || modifier == null) {
            return;
        }
        ChannelQueues entityQueues = QUEUES.computeIfAbsent(entityId, id -> new ChannelQueues());
        synchronized (entityQueues) {
            List<ModifierBucket> list = entityQueues.get(channel);
            while (list.size() <= offset) {
                list.add(new ModifierBucket());
            }
            list.get(offset).add(modifier);
        }
    }

    public static void queueSequential(UUID entityId, AttackChannel channel, AttackModifier... modifiers) {
        if (modifiers == null || modifiers.length == 0) {
            return;
        }
        ChannelQueues entityQueues = QUEUES.computeIfAbsent(entityId, id -> new ChannelQueues());
        synchronized (entityQueues) {
            List<ModifierBucket> list = entityQueues.get(channel);
            for (AttackModifier modifier : modifiers) {
                if (modifier != null) {
                    ModifierBucket bucket = new ModifierBucket();
                    bucket.add(modifier);
                    list.add(bucket);
                }
            }
        }
    }

    public static void queueForNextN(UUID entityId, AttackChannel channel, int count, AttackModifier modifier) {
        if (count <= 0 || modifier == null) {
            return;
        }
        ChannelQueues entityQueues = QUEUES.computeIfAbsent(entityId, id -> new ChannelQueues());
        synchronized (entityQueues) {
            List<ModifierBucket> list = entityQueues.get(channel);
            while (list.size() < count) {
                list.add(new ModifierBucket());
            }
            for (int i = 0; i < count; i++) {
                list.get(i).add(modifier);
            }
        }
    }

    /**
     * Drains slot 0 from BOTH {@code primaryChannel} (GUN or MELEE) and {@link AttackChannel#UNIVERSAL},
     * merging them into a single list of modifiers for the attack.
     */
    public static DrainedPair drain(UUID entityId, AttackChannel primaryChannel) {
        ChannelQueues entityQueues = QUEUES.get(entityId);
        if (entityQueues == null) {
            return DrainedPair.EMPTY;
        }
        synchronized (entityQueues) {
            ModifierBucket primary = pollFirst(entityQueues.get(primaryChannel));
            ModifierBucket universal = pollFirst(entityQueues.get(AttackChannel.UNIVERSAL));
            if (entityQueues.isEmpty()) {
                QUEUES.remove(entityId);
            }
            return new DrainedPair(primaryChannel, primary, universal);
        }
    }

    /**
     * Refunds a previously drained pair back to the front of their respective queues
     * (e.g. if a GunFireEvent failed to spawn any bullets due to ammo check).
     */
    public static void refundFront(UUID entityId, DrainedPair drained) {
        if (drained == null || drained.isEmpty()) {
            return;
        }
        ChannelQueues entityQueues = QUEUES.computeIfAbsent(entityId, id -> new ChannelQueues());
        synchronized (entityQueues) {
            if (drained.primary() != null && !drained.primary().isEmpty()) {
                entityQueues.get(drained.primaryChannel()).add(0, drained.primary());
            }
            if (drained.universal() != null && !drained.universal().isEmpty()) {
                entityQueues.get(AttackChannel.UNIVERSAL).add(0, drained.universal());
            }
        }
    }

    public static void clear(UUID entityId) {
        QUEUES.remove(entityId);
    }

    public static void clearAll() {
        QUEUES.clear();
    }

    private static ModifierBucket pollFirst(List<ModifierBucket> list) {
        return list.isEmpty() ? null : list.remove(0);
    }

    public record DrainedPair(AttackChannel primaryChannel, ModifierBucket primary, ModifierBucket universal) {
        public static final DrainedPair EMPTY = new DrainedPair(AttackChannel.UNIVERSAL, null, null);

        public boolean isEmpty() {
            return (primary == null || primary.isEmpty()) && (universal == null || universal.isEmpty());
        }

        public Collection<AttackModifier> mergedModifiers() {
            ModifierBucket merged = new ModifierBucket();
            if (primary != null) {
                merged.mergeFrom(primary);
            }
            if (universal != null) {
                merged.mergeFrom(universal);
            }
            return merged.values();
        }
    }

    private static final class ChannelQueues {
        private final EnumMap<AttackChannel, List<ModifierBucket>> map = new EnumMap<>(AttackChannel.class);

        ChannelQueues() {
            for (AttackChannel channel : AttackChannel.values()) {
                map.put(channel, new ArrayList<>());
            }
        }

        List<ModifierBucket> get(AttackChannel channel) {
            return map.get(channel);
        }

        boolean isEmpty() {
            for (List<ModifierBucket> list : map.values()) {
                if (!list.isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }
}
