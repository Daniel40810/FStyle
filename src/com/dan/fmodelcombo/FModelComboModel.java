package com.dan.fmodelcombo;

import javax.swing.ComboBoxModel;

/**
 * FModelComboModel &mdash; Vertrag f&uuml;r die Datenhaltung einer {@link FModelComboBox}.
 *
 * <p>Erweitert das Standard-{@link ComboBoxModel}, damit Implementierungen direkt per
 * {@code FModelComboBox.setModel(...)} eingesetzt werden k&ouml;nnen, erg&auml;nzt aber
 * bequeme Zugriffs- und &Auml;nderungsmethoden f&uuml;r {@link FModelEntry}s.</p>
 *
 * @author com.dan
 */
public interface FModelComboModel extends ComboBoxModel<FModelEntry> {

    /** F&uuml;gt einen Eintrag hinzu (z. B. einen frisch geladenen Blender-OBJ-Export). */
    void addEntry(FModelEntry entry);

    /** Entfernt einen Eintrag, falls vorhanden. */
    void removeEntry(FModelEntry entry);

    /** Anzahl der Eintraege &mdash; Kurzform fuer {@link #getSize()}. */
    int size();

    /** Eintrag an Index {@code i} &mdash; Kurzform fuer {@link #getElementAt(int)}. */
    FModelEntry entryAt(int i);
}
