package com.dan.fdatahelix;

/**
 * Die beiden Stränge der Doppelhelix.
 *
 * <p>Ein Datenpunkt ({@link FHelixPair}) besteht immer aus genau einem Wert je
 * Strang. Welche Bedeutung die Stränge tragen, legt das Model über
 * {@link FDataHelixModel#getSeriesName(FHelixStrand)} fest &mdash; typischerweise
 * Soll/Ist, Vorjahr/Aktuell oder Plan/Prognose.</p>
 *
 * @author com.dan
 */
public enum FHelixStrand {

    /** Vorderer Strang bei Rotation 0 &mdash; per Konvention die Referenzreihe (z.&nbsp;B. Soll). */
    A,

    /** Gegenüberliegender Strang, um 180&deg; versetzt (z.&nbsp;B. Ist). */
    B;

    /** Der jeweils andere Strang. */
    public FHelixStrand other() {
        return (this == A) ? B : A;
    }
}
