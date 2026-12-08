package com.dan.fdetailpanel;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenmodell für das {@link FDetailPanel}: Titel, Untertitel,
 * optionale Akzentfarbe und eine geordnete Feldliste.
 *
 * Änderungen propagieren über PropertyChangeSupport:
 * <ul>
 *   <li>{@code "field"}  — ein Feldwert hat sich geändert (newValue = FDetailField)</li>
 *   <li>{@code "fields"} — Feldliste strukturell geändert</li>
 *   <li>{@code "commit"} / {@code "revert"} — Modell wurde gespeichert/zurückgesetzt</li>
 * </ul>
 */
public interface FDetailModel {

    String getTitle();

    /** Untertitel unter dem Titel (z. B. "Polygon · 47 Vertices"); darf null sein. */
    String getSubtitle();

    /** Akzentfarbe der Hauptkarte (z. B. Feature-Farbe); null = Theme-Primary. */
    java.awt.Color getAccentColor();

    /** Unveränderliche, geordnete Feldliste. */
    List<FDetailField> getFields();

    FDetailField getField(String name);

    /** true, wenn mindestens ein Feld ungespeicherte Änderungen hat. */
    boolean isDirty();

    /** Übernimmt alle aktuellen Werte als Original. */
    void commit();

    /** Setzt alle Felder auf ihre Originalwerte zurück. */
    void revert();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
