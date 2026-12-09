package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.api.StatAccumulator;
import com.cylee.cattributes.api.mag.MagCondition;
import com.cylee.cattributes.api.mag.MagazineModifier;
import com.cylee.cattributes.modifier.AttributeAttackModifier;
import com.cylee.cattributes.registry.ModAttributes;
import com.tacz.guns.api.item.IGun;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages per-gun {@link MagazineState} on the server and syncs active stat modifiers
 * to the gun's {@link ItemStack} NBT so client-side RPM and animation speed stay in sync.
 */
public final class MagazineTracker {
    private static final String TAG_ROOT = "cattributes_mag";
    private static final String TAG_ID = "id";
    private static final String TAG_LOADED_SIZE = "loaded_size";
    private static final String TAG_SHOTS_FIRED = "shots_fired";
    private static final String TAG_ACTIVE_STATS = "active_stats";
    private static final String TAG_ACTIVE_RELOAD_MULT = "active_reload_mult";

    private static final Map<UUID, MagazineState> STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, EntityMagQueues> ENTITY_QUEUES = new ConcurrentHashMap<>();

    private MagazineTracker() {}

    public static int getRemainingAmmo(ItemStack gunStack) {
        if (gunStack == null || gunStack.isEmpty() || !(gunStack.getItem() instanceof IGun iGun)) {
            return 0;
        }
        return iGun.getCurrentAmmoCount(gunStack) + (iGun.hasBulletInBarrel(gunStack) ? 1 : 0);
    }

    public static void addCurrentMag(ItemStack gunStack, MagazineModifier modifier) {
        if (!isGun(gunStack) || modifier == null) return;
        MagazineState state = getOrCreateState(gunStack);
        synchronized (state) {
            if (state.getLoadedMagSize() <= 0) {
                state.setLoadedMagSize(getRemainingAmmo(gunStack));
            }
            state.addCurrentMag(modifier);
            syncToNbt(gunStack, state);
        }
    }

    public static void queueMagAtOffset(ItemStack gunStack, int offset, MagazineModifier modifier) {
        if (!isGun(gunStack) || modifier == null) return;
        MagazineState state = getOrCreateState(gunStack);
        synchronized (state) {
            state.queueMagAtOffset(offset, modifier);
            syncToNbt(gunStack, state);
        }
    }

    public static void queueForNextNMags(ItemStack gunStack, int count, MagazineModifier modifier) {
        if (!isGun(gunStack) || modifier == null) return;
        MagazineState state = getOrCreateState(gunStack);
        synchronized (state) {
            state.queueForNextNMags(count, modifier);
            syncToNbt(gunStack, state);
        }
    }

    public static void queueReloadAtOffset(ItemStack gunStack, int offset, AttackModifier modifier) {
        if (!isGun(gunStack) || modifier == null) return;
        MagazineState state = getOrCreateState(gunStack);
        synchronized (state) {
            state.queueReloadAtOffset(offset, modifier);
            syncToNbt(gunStack, state);
        }
    }

    public static void queueForNextNReloads(ItemStack gunStack, int count, AttackModifier modifier) {
        if (!isGun(gunStack) || modifier == null) return;
        MagazineState state = getOrCreateState(gunStack);
        synchronized (state) {
            state.queueForNextNReloads(count, modifier);
            syncToNbt(gunStack, state);
        }
    }

    public static void queueEntityMagAtOffset(UUID entityId, int offset, MagazineModifier modifier) {
        if (entityId == null || offset < 0 || modifier == null) return;
        EntityMagQueues queues = ENTITY_QUEUES.computeIfAbsent(entityId, id -> new EntityMagQueues());
        synchronized (queues) {
            while (queues.queuedMagazines.size() <= offset) {
                queues.queuedMagazines.add(new ArrayList<>());
            }
            queues.queuedMagazines.get(offset).add(modifier);
        }
    }

    public static void queueEntityForNextNMags(UUID entityId, int count, MagazineModifier modifier) {
        if (entityId == null || count <= 0 || modifier == null) return;
        EntityMagQueues queues = ENTITY_QUEUES.computeIfAbsent(entityId, id -> new EntityMagQueues());
        synchronized (queues) {
            while (queues.queuedMagazines.size() < count) {
                queues.queuedMagazines.add(new ArrayList<>());
            }
            for (int i = 0; i < count; i++) {
                queues.queuedMagazines.get(i).add(modifier);
            }
        }
    }

    public static void queueEntityReloadAtOffset(UUID entityId, int offset, AttackModifier modifier) {
        if (entityId == null || offset < 0 || modifier == null) return;
        EntityMagQueues queues = ENTITY_QUEUES.computeIfAbsent(entityId, id -> new EntityMagQueues());
        synchronized (queues) {
            while (queues.queuedReloads.size() <= offset) {
                queues.queuedReloads.add(new ArrayList<>());
            }
            queues.queuedReloads.get(offset).add(modifier);
        }
    }

    public static void queueEntityForNextNReloads(UUID entityId, int count, AttackModifier modifier) {
        if (entityId == null || count <= 0 || modifier == null) return;
        EntityMagQueues queues = ENTITY_QUEUES.computeIfAbsent(entityId, id -> new EntityMagQueues());
        synchronized (queues) {
            while (queues.queuedReloads.size() < count) {
                queues.queuedReloads.add(new ArrayList<>());
            }
            for (int i = 0; i < count; i++) {
                queues.queuedReloads.get(i).add(modifier);
            }
        }
    }

    public static void clearEntity(UUID entityId) {
        if (entityId != null) {
            ENTITY_QUEUES.remove(entityId);
        }
    }

    public static void clear(ItemStack gunStack) {
        if (gunStack == null || gunStack.isEmpty()) return;
        UUID id = getStateId(gunStack);
        if (id != null) {
            STATES.remove(id);
        }
        if (gunStack.hasTag()) {
            gunStack.getTag().remove(TAG_ROOT);
        }
    }

    public static void clearAll() {
        STATES.clear();
        ENTITY_QUEUES.clear();
    }

    /**
     * Called on server when a reload starts. Drains any queued NEXT_RELOAD modifiers from both
     * the entity and the gun stack, computes the effective reload speed multiplier, and writes it
     * to gun NBT for client animation sync.
     */
    public static double onReloadStarted(@Nullable LivingEntity shooter, ItemStack gunStack) {
        double baseMult = ModAttributes.getReloadSpeedMultiplier(shooter);
        if (!isGun(gunStack)) {
            return baseMult;
        }
        List<AttackModifier> reloadMods = new ArrayList<>();
        if (shooter != null) {
            reloadMods.addAll(pollEntityNextReload(shooter.getUUID()));
        }
        MagazineState state = getExistingState(gunStack);
        if (state != null) {
            synchronized (state) {
                reloadMods.addAll(state.pollNextReload());
            }
        }

        double effective = baseMult;
        if (!reloadMods.isEmpty()) {
            StatAccumulator acc = new StatAccumulator();
            Attribute reloadAttr = ModAttributes.RELOAD_SPEED_MULTIPLIER.get();
            for (AttackModifier mod : reloadMods) {
                if (mod instanceof AttributeAttackModifier attrMod && attrMod.attribute().equals(reloadAttr)) {
                    acc.add(attrMod.amount(), attrMod.operation());
                }
            }
            effective = reloadAttr.sanitizeValue(acc.apply(baseMult));
        }
        setActiveReloadMultNbt(gunStack, effective != baseMult ? effective : -1.0D);
        return Math.max(0.1D, effective);
    }

    /**
     * Called on server when a reload finishes or ends.
     * If {@code ammoFed} is true, transfers any queued entity-level and gun-level NEXT_MAG modifiers
     * onto this gun's active magazine and resets the shot counter.
     */
    public static void onReloadEnded(@Nullable LivingEntity shooter, ItemStack gunStack, boolean ammoFed, int currentAmmo) {
        if (!isGun(gunStack)) return;
        setActiveReloadMultNbt(gunStack, -1.0D);
        if (!ammoFed) return;

        List<MagazineModifier> entityMagMods = shooter != null ? pollEntityNextMag(shooter.getUUID()) : List.of();
        MagazineState state = getExistingState(gunStack);
        if (state == null && entityMagMods.isEmpty()) {
            return;
        }
        if (state == null) {
            state = getOrCreateState(gunStack);
        }
        synchronized (state) {
            state.advanceToNextMagazine(currentAmmo);
            for (MagazineModifier mod : entityMagMods) {
                state.addCurrentMag(mod);
            }
            if (state.isCompletelyEmpty()) {
                clear(gunStack);
            } else {
                syncToNbt(gunStack, state);
            }
        }
    }

    /**
     * Called on server during GunFireEvent.
     * Returns all active magazine modifiers whose condition matches the current shot, then increments shotsFiredInMag.
     */
    public static List<AttackModifier> collectModifiersForShot(ItemStack gunStack) {
        if (!isGun(gunStack)) return List.of();
        MagazineState state = getExistingState(gunStack);
        if (state == null) return List.of();

        synchronized (state) {
            int remaining = getRemainingAmmo(gunStack);
            if (state.getLoadedMagSize() <= 0) {
                state.setLoadedMagSize(remaining);
            }
            int loadedSize = state.getLoadedMagSize();
            int shotsFired = state.getShotsFiredInMag();

            List<AttackModifier> matching = new ArrayList<>();
            for (MagazineModifier magMod : state.getActiveModifiers()) {
                if (magMod.condition().test(loadedSize, shotsFired, remaining)) {
                    matching.add(magMod.modifier());
                }
            }
            state.incrementShotsFired();
            syncToNbt(gunStack, state);
            return matching;
        }
    }

    /**
     * Evaluates the effective RPM multiplier for {@code shooter} holding {@code gunStack},
     * combining the entity's {@code rpm_multiplier} attribute with any active matching magazine modifiers.
     * Safe to call on BOTH client and server (reads synced ItemStack NBT).
     */
    public static double getEffectiveRpmMultiplier(@Nullable LivingEntity shooter, @Nullable ItemStack gunStack) {
        double base = ModAttributes.getRpmMultiplier(shooter);
        if (!isGun(gunStack) || !gunStack.hasTag() || !gunStack.getTag().contains(TAG_ROOT, Tag.TAG_COMPOUND)) {
            return base;
        }
        CompoundTag root = gunStack.getTag().getCompound(TAG_ROOT);
        if (!root.contains(TAG_ACTIVE_STATS, Tag.TAG_LIST)) {
            return base;
        }
        int loadedSize = root.getInt(TAG_LOADED_SIZE);
        int shotsFired = root.getInt(TAG_SHOTS_FIRED);
        int remaining = getRemainingAmmo(gunStack);
        if (loadedSize <= 0) {
            loadedSize = remaining;
        }

        Attribute rpmAttr = ModAttributes.RPM_MULTIPLIER.get();
        ResourceLocation rpmId = ForgeRegistries.ATTRIBUTES.getKey(rpmAttr);
        if (rpmId == null) {
            return base;
        }

        StatAccumulator acc = new StatAccumulator();
        boolean any = false;
        ListTag list = root.getList(TAG_ACTIVE_STATS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!rpmId.toString().equals(entry.getString("attr"))) {
                continue;
            }
            MagCondition cond = MagCondition.fromNbt(entry.getCompound("cond"));
            if (cond.test(loadedSize, shotsFired, remaining)) {
                AttributeModifier.Operation op = AttributeModifier.Operation.fromValue(entry.getInt("op"));
                acc.add(entry.getDouble("amount"), op);
                any = true;
            }
        }
        if (!any) {
            return base;
        }
        return Math.max(0.1D, rpmAttr.sanitizeValue(acc.apply(base)));
    }

    /**
     * Returns the effective reload speed multiplier for client animation scaling,
     * honoring any active NEXT_RELOAD boost synced via NBT.
     */
    public static double getEffectiveReloadSpeedForClient(@Nullable LivingEntity shooter, @Nullable ItemStack gunStack) {
        if (isGun(gunStack) && gunStack.hasTag() && gunStack.getTag().contains(TAG_ROOT, Tag.TAG_COMPOUND)) {
            CompoundTag root = gunStack.getTag().getCompound(TAG_ROOT);
            if (root.contains(TAG_ACTIVE_RELOAD_MULT, Tag.TAG_DOUBLE)) {
                double synced = root.getDouble(TAG_ACTIVE_RELOAD_MULT);
                if (synced > 0.0D) {
                    return Math.max(0.1D, synced);
                }
            }
        }
        return ModAttributes.getReloadSpeedMultiplier(shooter);
    }

    private static List<AttackModifier> pollEntityNextReload(UUID entityId) {
        EntityMagQueues queues = ENTITY_QUEUES.get(entityId);
        if (queues == null) return List.of();
        synchronized (queues) {
            List<AttackModifier> polled = queues.queuedReloads.isEmpty() ? List.of() : queues.queuedReloads.remove(0);
            if (queues.isEmpty()) {
                ENTITY_QUEUES.remove(entityId);
            }
            return polled;
        }
    }

    private static List<MagazineModifier> pollEntityNextMag(UUID entityId) {
        EntityMagQueues queues = ENTITY_QUEUES.get(entityId);
        if (queues == null) return List.of();
        synchronized (queues) {
            List<MagazineModifier> polled = queues.queuedMagazines.isEmpty() ? List.of() : queues.queuedMagazines.remove(0);
            if (queues.isEmpty()) {
                ENTITY_QUEUES.remove(entityId);
            }
            return polled;
        }
    }

    private static final class EntityMagQueues {
        final List<List<MagazineModifier>> queuedMagazines = new ArrayList<>();
        final List<List<AttackModifier>> queuedReloads = new ArrayList<>();

        boolean isEmpty() {
            return queuedMagazines.isEmpty() && queuedReloads.isEmpty();
        }
    }

    private static boolean isGun(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof IGun;
    }

    @Nullable
    private static UUID getStateId(ItemStack gunStack) {
        if (!gunStack.hasTag() || !gunStack.getTag().contains(TAG_ROOT, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag root = gunStack.getTag().getCompound(TAG_ROOT);
        return root.hasUUID(TAG_ID) ? root.getUUID(TAG_ID) : null;
    }

    @Nullable
    private static MagazineState getExistingState(ItemStack gunStack) {
        UUID id = getStateId(gunStack);
        if (id == null) {
            return null;
        }
        MagazineState state = STATES.get(id);
        if (state == null) {
            // Reconstruct active stat modifiers from NBT after world reload
            state = restoreFromNbt(gunStack);
            if (state != null) {
                STATES.put(id, state);
            }
        }
        return state;
    }

    private static MagazineState getOrCreateState(ItemStack gunStack) {
        UUID id = getStateId(gunStack);
        if (id == null) {
            id = UUID.randomUUID();
            CompoundTag root = gunStack.getOrCreateTagElement(TAG_ROOT);
            root.putUUID(TAG_ID, id);
        }
        return STATES.computeIfAbsent(id, k -> {
            MagazineState restored = restoreFromNbt(gunStack);
            return restored != null ? restored : new MagazineState(getRemainingAmmo(gunStack));
        });
    }

    @Nullable
    private static MagazineState restoreFromNbt(ItemStack gunStack) {
        if (!gunStack.hasTag() || !gunStack.getTag().contains(TAG_ROOT, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag root = gunStack.getTag().getCompound(TAG_ROOT);
        if (!root.contains(TAG_ACTIVE_STATS, Tag.TAG_LIST)) {
            return null;
        }
        MagazineState state = new MagazineState(root.getInt(TAG_LOADED_SIZE));
        int shots = root.getInt(TAG_SHOTS_FIRED);
        for (int i = 0; i < shots; i++) {
            state.incrementShotsFired();
        }
        ListTag list = root.getList(TAG_ACTIVE_STATS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation attrId = ResourceLocation.tryParse(entry.getString("attr"));
            if (attrId == null) continue;
            Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(attrId);
            if (attr == null) continue;
            AttributeModifier.Operation op = AttributeModifier.Operation.fromValue(entry.getInt("op"));
            double amount = entry.getDouble("amount");
            MagCondition cond = MagCondition.fromNbt(entry.getCompound("cond"));
            state.addCurrentMag(new MagazineModifier(new AttributeAttackModifier(attr, amount, op), cond));
        }
        return state;
    }

    private static void syncToNbt(ItemStack gunStack, MagazineState state) {
        CompoundTag root = gunStack.getOrCreateTagElement(TAG_ROOT);
        root.putInt(TAG_LOADED_SIZE, state.getLoadedMagSize());
        root.putInt(TAG_SHOTS_FIRED, state.getShotsFiredInMag());

        ListTag statsList = new ListTag();
        for (MagazineModifier magMod : state.getActiveModifiers()) {
            if (magMod.modifier() instanceof AttributeAttackModifier attrMod) {
                ResourceLocation attrKey = ForgeRegistries.ATTRIBUTES.getKey(attrMod.attribute());
                CompoundTag condTag = magMod.condition().toNbt();
                if (attrKey != null && condTag != null) {
                    CompoundTag entry = new CompoundTag();
                    entry.putString("attr", attrKey.toString());
                    entry.putInt("op", attrMod.operation().toValue());
                    entry.putDouble("amount", attrMod.amount());
                    entry.put("cond", condTag);
                    statsList.add(entry);
                }
            }
        }
        root.put(TAG_ACTIVE_STATS, statsList);
    }

    private static void setActiveReloadMultNbt(ItemStack gunStack, double mult) {
        if (mult > 0.0D) {
            CompoundTag root = gunStack.getOrCreateTagElement(TAG_ROOT);
            root.putDouble(TAG_ACTIVE_RELOAD_MULT, mult);
        } else if (gunStack.hasTag() && gunStack.getTag().contains(TAG_ROOT, Tag.TAG_COMPOUND)) {
            gunStack.getTag().getCompound(TAG_ROOT).remove(TAG_ACTIVE_RELOAD_MULT);
        }
    }
}
