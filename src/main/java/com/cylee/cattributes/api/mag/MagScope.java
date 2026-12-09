package com.cylee.cattributes.api.mag;

/**
 * Defines when a {@link MagazineModifier} activates and how long it lasts.
 */
public enum MagScope {
    /** Applies immediately to the currently loaded magazine until the next reload finishes. */
    CURRENT_MAG,
    /** Activates when the next reload completes and lasts for that magazine. */
    NEXT_MAG,
    /** Applies to the next reload itself (e.g. +35% reload speed on next reload). */
    NEXT_RELOAD
}
