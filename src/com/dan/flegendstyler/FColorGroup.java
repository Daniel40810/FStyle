package com.dan.flegendstyler;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Eine benannte Farbgruppe (z. B. "Straßenklassen", "Auslastung",
 * "Gebäudetypen") — eine geordnete Liste von Label→Farbe-Zuordnungen,
 * die als Ganzes auf einen Layer der {@code FMapLegend} angewendet werden kann.
 */
public final class FColorGroup {

    private final long id;
    private String name;
    private final List<FColorGroupEntry> entries = new ArrayList<>();

    public FColorGroup(long id, String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FColorGroup addEntry(String label, Color color) {
        entries.add(new FColorGroupEntry(label, color));
        return this;
    }

    public void removeEntry(FColorGroupEntry entry) {
        entries.remove(entry);
    }

    public List<FColorGroupEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    /** Direkter Zugriff für Editoren (bewusst mutable, kein defensives Copy für UI-Bindung). */
    List<FColorGroupEntry> mutableEntries() {
        return entries;
    }

    @Override
    public String toString() {
        return name;
    }
}
