package com.dan.fdal;

/**
 * Unterstützte SQL-Aggregatfunktionen für {@link FAbstractRepository#aggregate}
 * und {@link FAbstractRepository#groupBy}.
 *
 * <p>Der Enum-Name entspricht direkt dem SQL-Funktionsnamen (COUNT/SUM/AVG/MIN/MAX),
 * sodass er ohne Übersetzungstabelle ins generierte SQL eingesetzt werden kann.</p>
 *
 * @author com.dan
 */
public enum FAggregation {
    COUNT,
    SUM,
    AVG,
    MIN,
    MAX
}
