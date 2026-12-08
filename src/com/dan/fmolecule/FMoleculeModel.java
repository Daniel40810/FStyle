package com.dan.fmolecule;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag des {@link FMoleculeMenu}.
 *
 * <p>Das Modell liefert die Wurzel-Atome und benachrichtigt per
 * PropertyChangeEvent ueber Aenderungen. Die Komponente haengt ausschliesslich
 * an diesem Interface, nie an {@link DefaultFMoleculeModel}.</p>
 *
 * <p>Gefeuerte Property-Namen: {@code "atoms"} (Struktur geaendert),
 * {@code "badge"}, {@code "enabled"}.</p>
 *
 * @author com.dan
 */
public interface FMoleculeModel {

    /** Property-Name fuer Strukturaenderungen. */
    String PROP_ATOMS = "atoms";

    /** Property-Name fuer Badge-Aenderungen. */
    String PROP_BADGE = "badge";

    /** Property-Name fuer Enabled-Aenderungen. */
    String PROP_ENABLED = "enabled";

    /** Atome der Wurzelschale, nie null. */
    List<FMoleculeAtom> getRootAtoms();

    /** Sucht im gesamten Baum; null wenn nicht gefunden. */
    FMoleculeAtom findById(String id);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
