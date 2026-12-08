package com.dan.fmolecule;

/**
 * Ereignisse des {@link FMoleculeMenu}.
 *
 * @author com.dan
 */
public interface FMoleculeMenuListener {

    /**
     * Ein Blatt-Atom wurde ausgeloest (Klick oder Enter auf dem Tastaturfokus).
     * Atome mit Kindern loesen stattdessen {@link #shellChanged} aus.
     */
    void atomActivated(FMoleculeMenu source, FMoleculeAtom atom);

    /**
     * Die Schale hat gewechselt.
     *
     * @param nucleus das Atom, das jetzt der Kern ist, oder {@code null} fuer die Wurzelschale
     */
    void shellChanged(FMoleculeMenu source, FMoleculeAtom nucleus);

    /**
     * Die Maus zeigt auf ein anderes Atom.
     *
     * @param atom das Atom unter der Maus, oder {@code null} wenn keines
     */
    void atomHovered(FMoleculeMenu source, FMoleculeAtom atom);
}
