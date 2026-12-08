package com.dan.fdal.text;

/**
 * Ein einzelner Treffer aus {@link FTextSearchEngine#search}. Kapselt die vom
 * aufrufer-eigenen {@code FRowMapper} gemappte Entität zusammen mit dem
 * Oracle-CTXSYS-Relevanz-Score der Zeile.
 *
 * @param <T> Entitätstyp, wie ihn der übergebene FRowMapper liefert.
 */
public final class FTextSearchResult<T> implements Comparable<FTextSearchResult<T>> {

    private final T entity;
    private final int score;

    public FTextSearchResult(T entity, int score) {
        this.entity = entity;
        this.score = score;
    }

    public T getEntity() {
        return entity;
    }

    /**
     * Oracle-CTXSYS {@code SCORE()}-Wert, typischerweise 0..100 (kein linearer
     * Prozentwert, aber innerhalb einer Ergebnismenge gut vergleichbar).
     */
    public int getScore() {
        return score;
    }

    public boolean isHighRelevance() {
        return score >= 80;
    }

    public boolean isLowRelevance() {
        return score < 30;
    }

    /** Absteigend nach Score (höchste Relevanz zuerst) - konsistent mit der SQL-ORDER-BY der Engine. */
    @Override
    public int compareTo(FTextSearchResult<T> other) {
        return Integer.compare(other.score, this.score);
    }

    @Override
    public String toString() {
        return "FTextSearchResult{score=" + score + ", entity=" + entity + "}";
    }
}
