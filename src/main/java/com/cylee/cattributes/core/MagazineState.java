package com.cylee.cattributes.core;

import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.api.mag.MagazineModifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-side runtime state for a single TaCZ gun ItemStack's current and queued magazines.
 */
public final class MagazineState {
    private int loadedMagSize;
    private int shotsFiredInMag;
    private final List<MagazineModifier> activeModifiers = new ArrayList<>();
    private final List<List<MagazineModifier>> queuedMagazines = new ArrayList<>();
    private final List<List<AttackModifier>> queuedReloads = new ArrayList<>();

    public MagazineState(int initialMagSize) {
        this.loadedMagSize = Math.max(0, initialMagSize);
        this.shotsFiredInMag = 0;
    }

    public int getLoadedMagSize() {
        return loadedMagSize;
    }

    public void setLoadedMagSize(int loadedMagSize) {
        this.loadedMagSize = Math.max(0, loadedMagSize);
    }

    public int getShotsFiredInMag() {
        return shotsFiredInMag;
    }

    public void incrementShotsFired() {
        this.shotsFiredInMag++;
    }

    public List<MagazineModifier> getActiveModifiers() {
        return activeModifiers;
    }

    public void addCurrentMag(MagazineModifier modifier) {
        activeModifiers.add(modifier);
    }

    public void queueMagAtOffset(int offset, MagazineModifier modifier) {
        if (offset < 0) return;
        while (queuedMagazines.size() <= offset) {
            queuedMagazines.add(new ArrayList<>());
        }
        queuedMagazines.get(offset).add(modifier);
    }

    public void queueForNextNMags(int count, MagazineModifier modifier) {
        if (count <= 0) return;
        while (queuedMagazines.size() < count) {
            queuedMagazines.add(new ArrayList<>());
        }
        for (int i = 0; i < count; i++) {
            queuedMagazines.get(i).add(modifier);
        }
    }

    public void queueReloadAtOffset(int offset, AttackModifier modifier) {
        if (offset < 0) return;
        while (queuedReloads.size() <= offset) {
            queuedReloads.add(new ArrayList<>());
        }
        queuedReloads.get(offset).add(modifier);
    }

    public void queueForNextNReloads(int count, AttackModifier modifier) {
        if (count <= 0) return;
        while (queuedReloads.size() < count) {
            queuedReloads.add(new ArrayList<>());
        }
        for (int i = 0; i < count; i++) {
            queuedReloads.get(i).add(modifier);
        }
    }

    public List<AttackModifier> pollNextReload() {
        return queuedReloads.isEmpty() ? List.of() : queuedReloads.remove(0);
    }

    public void advanceToNextMagazine(int newLoadedSize) {
        this.activeModifiers.clear();
        if (!queuedMagazines.isEmpty()) {
            this.activeModifiers.addAll(queuedMagazines.remove(0));
        }
        this.loadedMagSize = Math.max(0, newLoadedSize);
        this.shotsFiredInMag = 0;
    }

    public void clearAll() {
        activeModifiers.clear();
        queuedMagazines.clear();
        queuedReloads.clear();
    }

    public boolean isCompletelyEmpty() {
        return activeModifiers.isEmpty() && queuedMagazines.isEmpty() && queuedReloads.isEmpty();
    }
}
