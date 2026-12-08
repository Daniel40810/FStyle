package com.dan.fdatastream;

/**
 * Liefert den Inhalt des aufgeklappten Detail-Bereichs einer Kapsel.
 *
 * <p>Ohne eigenen Provider zeigt {@link FDataStream} automatisch alle Lanes als
 * Label/Wert-Paare plus — falls vorhanden — die erste Sparkline-Spur.</p>
 *
 * @author com.dan
 */
public interface FDetailProvider {

    /**
     * Label/Wert-Paare für die Detailansicht.
     *
     * @param model    das Datenmodell
     * @param rowModel Zeilenindex im Model
     * @return Array von {@code {label, wert}}-Paaren, nie {@code null}
     */
    String[][] getDetails(FDataStreamModel model, int rowModel);

    /**
     * Optionale Verlaufsreihe, die rechts im Detailbereich gezeichnet wird.
     *
     * @return Zahlenreihe oder {@code null}
     */
    default double[] getSeries(FDataStreamModel model, int rowModel) {
        return null;
    }
}
