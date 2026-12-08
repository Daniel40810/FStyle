package com.dan.fspectrumpicker;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag der {@link FSpectrumPicker}.
 *
 * <p>Die Komponente rendert ausschließlich aus dem Model. Änderungen werden über
 * {@link PropertyChangeListener} gemeldet; verwendete Property-Namen:</p>
 *
 * <ul>
 *   <li>{@code "entries"} &mdash; die Linienliste hat sich geändert</li>
 *   <li>{@code "bands"} &mdash; die Bandaufteilung hat sich geändert</li>
 *   <li>{@code "selectedIndex"} &mdash; die Auswahl hat sich geändert</li>
 * </ul>
 *
 * @author com.dan
 */
public interface FSpectrumPickerModel {

    /** Anzahl der Emissionslinien. */
    int getEntryCount();

    /** Linie an {@code index} oder {@code null} bei ungültigem Index. */
    FSpectralEntry getEntry(int index);

    /** Anzahl der Bänder; darf 0 sein. */
    int getBandCount();

    /** Band an {@code index} oder {@code null} bei ungültigem Index. */
    FSpectrumBand getBand(int index);

    /** Index der gewählten Linie oder {@code -1}. */
    int getSelectedIndex();

    /** Setzt die Auswahl; {@code -1} löscht sie. */
    void setSelectedIndex(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
