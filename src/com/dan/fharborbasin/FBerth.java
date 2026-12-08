package com.dan.fharborbasin;

/**
 * Ein Liegeplatz am Kai. Die Position ergibt sich aus {@link #getSide() Kai-Seite} und
 * {@link #getSlot() Slot-Index} (0 = beckenseitig hinten, aufsteigend Richtung Hafeneinfahrt) —
 * die konkrete Weltkoordinate berechnet {@link FHarborBasin} aus der Beckengeometrie.
 *
 * <p>Ein Liegeplatz kann Kräne tragen ({@link #getCraneCount()}); nur an solchen Plätzen ist
 * eine sichtbare Umschlag-Animation möglich.</p>
 */
public class FBerth {

    private String id;
    private String label;
    private FQuaySide side;
    private int slot;
    private int craneCount;
    private boolean active;

    /** No-arg Konstruktor für JavaBean-/Palette-Nutzung. */
    public FBerth() {
        this("B0", "Liegeplatz", FQuaySide.WEST, 0, 2);
    }

    public FBerth(String id, String label, FQuaySide side, int slot, int craneCount) {
        this.id = id;
        this.label = label;
        this.side = side == null ? FQuaySide.WEST : side;
        this.slot = Math.max(0, slot);
        this.craneCount = Math.max(0, craneCount);
        this.active = true;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public FQuaySide getSide() {
        return side;
    }

    public void setSide(FQuaySide side) {
        this.side = side == null ? FQuaySide.WEST : side;
    }

    public int getSlot() {
        return slot;
    }

    public void setSlot(int slot) {
        this.slot = Math.max(0, slot);
    }

    /** Anzahl Portalkräne an diesem Liegeplatz (0 = kein Umschlag möglich). */
    public int getCraneCount() {
        return craneCount;
    }

    public void setCraneCount(int craneCount) {
        this.craneCount = Math.max(0, craneCount);
    }

    /** Gesperrte Liegeplätze werden gedimmt gezeichnet und nicht belegt. */
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return label + " (" + side.getLabel() + ", Slot " + slot + ")";
    }
}
