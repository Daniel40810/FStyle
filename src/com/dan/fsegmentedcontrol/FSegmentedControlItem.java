package com.dan.fsegmentedcontrol;

/**
 * Unveraenderliches Wert-Objekt fuer ein einzelnes Segment. Phase 1: reine
 * Text-Labels (kein Icon) — {@code id} ist optional und dient der
 * programmatischen Auswahl unabhaengig vom Index (z. B. nach Uebersetzung
 * der Labels).
 */
public final class FSegmentedControlItem {

    private final String label;
    private final String id;

    public FSegmentedControlItem(String label) {
        this(label, label);
    }

    public FSegmentedControlItem(String label, String id) {
        if (label == null) {
            throw new IllegalArgumentException("label darf nicht null sein");
        }
        this.label = label;
        this.id = (id != null) ? id : label;
    }

    public String getLabel() {
        return label;
    }

    public String getId() {
        return id;
    }

    @Override
    public String toString() {
        return label;
    }
}
