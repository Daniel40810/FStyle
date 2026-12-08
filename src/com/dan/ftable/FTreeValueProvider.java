package com.dan.ftable;

/**
 * Liefert den Zellwert einer Modellspalte aus dem {@code userObject} eines
 * {@link FTreeNode}. Trennt die Baumstruktur (Model) von der fachlichen
 * Datenklasse — {@link DefaultFTreeTableModel} kennt nur {@code FTreeNode<T>},
 * nicht deren Inhalt.
 *
 * <pre>{@code
 * FTreeValueProvider<Gemeinde> vp = (g, col) -> {
 *     switch (col) {
 *         case 0: return g.getName();       // Spalte 0 wird trotzdem vom
 *         case 1: return g.getFlaecheKm2(); // TreeRenderer ueberschrieben
 *         case 2: return g.getEinwohner();
 *         default: return null;
 *     }
 * };
 * }</pre>
 */
public interface FTreeValueProvider<T> {
    Object getValue(T userObject, int columnIndex);
}
