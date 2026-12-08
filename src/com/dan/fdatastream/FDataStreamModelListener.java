package com.dan.fdatastream;

import java.util.EventListener;

/**
 * Änderungs-Callback eines {@link FDataStreamModel}.
 *
 * <p>Die Trennung in zwei Methoden ist Absicht: {@link #valueChanged} löst in
 * {@link FDataStream} nur einen <i>Puls</i> auf der betroffenen Kapsel aus (und
 * lässt die Liquid-Säule auf den neuen Wert steigen), während
 * {@link #rowsChanged} das komplette Layout neu aufbaut.</p>
 *
 * @author com.dan
 */
public interface FDataStreamModelListener extends EventListener {

    /** Struktur oder Zeilenmenge hat sich geändert — Layout neu aufbauen. */
    void rowsChanged(FDataStreamModel model);

    /** Ein einzelner Wert hat sich geändert — Puls + Wert-Animation. */
    void valueChanged(FDataStreamModel model, int row, int column);
}
