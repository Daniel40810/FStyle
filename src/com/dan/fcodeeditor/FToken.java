package com.dan.fcodeeditor;

/**
 * Unveränderliches Token: Zeichen-Spanne {@code [start, end)} im Gesamttext
 * plus {@link FTokenType}-Kategorie. Reine Datenklasse ohne Rendering-Bezug.
 */
public final class FToken {

    private final int start;
    private final int end;
    private final FTokenType type;

    public FToken(int start, int end, FTokenType type) {
        if (end < start) throw new IllegalArgumentException("end < start");
        this.start = start;
        this.end = end;
        this.type = type;
    }

    public int getStart() { return start; }
    public int getEnd() { return end; }
    public int getLength() { return end - start; }
    public FTokenType getType() { return type; }

    @Override
    public String toString() {
        return type + "[" + start + ".." + end + ")";
    }
}
