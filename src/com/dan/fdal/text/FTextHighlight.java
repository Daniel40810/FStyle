package com.dan.fdal.text;

import java.util.ArrayList;
import java.util.List;

/**
 * Hilfsklasse zum Parsen von CTXSYS-Highlight-Markup (siehe
 * {@link FTextSearchEngine#searchWithHighlight}) in Klartext-/Highlight-Segmente,
 * sowie zum Zuschneiden eines lesbaren Ausschnitts rund um den ersten Treffer.
 *
 * <p>Nutzt bewusst unsichtbare Steuerzeichen (ASCII SOH/STX) als Marker statt
 * HTML-Tags: Quelltext kann selbst {@code < > &} enthalten, das beim naiven
 * "als HTML rendern" brechen wuerde. Die eigentliche Darstellung (Fettdruck,
 * Farbe) macht die aufrufende UI (siehe {@code HighlightCellRenderer} im
 * DocumentSearchStudio) per eigenem Graphics2D-Painting.</p>
 */
public final class FTextHighlight {

    /** Markiert den Beginn eines Treffers im von CTX_DOC.MARKUP erzeugten Text. */
    public static final String START_MARKER = "\u0001";

    /** Markiert das Ende eines Treffers. */
    public static final String END_MARKER = "\u0002";

    private FTextHighlight() { }

    /** Ein zusammenhaengendes Text-Teilstueck: entweder normaler Text oder ein Treffer. */
    public static final class Segment {
        private final String text;
        private final boolean highlighted;

        public Segment(String text, boolean highlighted) {
            this.text = text;
            this.highlighted = highlighted;
        }

        public String getText() {
            return text;
        }

        public boolean isHighlighted() {
            return highlighted;
        }

        @Override
        public String toString() {
            return highlighted ? "[" + text + "]" : text;
        }
    }

    /**
     * Zerlegt einen mit {@link #START_MARKER}/{@link #END_MARKER} markierten String
     * in eine Liste von Segmenten. Text ausserhalb der Marker ist normal,
     * Text dazwischen ist {@code highlighted}. Fehlende Marker werden tolerant
     * behandelt (z. B. bei einem am Fensterrand abgeschnittenen Ausschnitt).
     */
    public static List<Segment> parse(String marked) {
        List<Segment> segments = new ArrayList<>();
        if (marked == null || marked.isEmpty()) {
            return segments;
        }
        int pos = 0;
        int len = marked.length();
        while (pos < len) {
            int startIdx = marked.indexOf(START_MARKER, pos);
            if (startIdx < 0) {
                segments.add(new Segment(marked.substring(pos), false));
                break;
            }
            if (startIdx > pos) {
                segments.add(new Segment(marked.substring(pos, startIdx), false));
            }
            int contentStart = startIdx + START_MARKER.length();
            int endIdx = marked.indexOf(END_MARKER, contentStart);
            if (endIdx < 0) {
                segments.add(new Segment(marked.substring(contentStart), true));
                break;
            }
            segments.add(new Segment(marked.substring(contentStart, endIdx), true));
            pos = endIdx + END_MARKER.length();
        }
        return segments;
    }

    /**
     * Schneidet einen lesbaren Ausschnitt rund um den ERSTEN Treffer aus einem
     * markierten Volltext aus - {@code contextChars} Zeichen vor dem Start-Marker
     * und nach dem End-Marker des ersten Treffers. Abgeschnittene Raender
     * bekommen ein "..." Praefix/Suffix. Marker bleiben im Ergebnis erhalten
     * (zum spaeteren {@link #parse}).
     *
     * <p>Gibt es keinen Treffer (keine Marker gefunden - z. B. weil die
     * Query nur auf eine andere Spalte gematcht hat), wird einfach der Anfang
     * des Texts zurueckgegeben.</p>
     */
    public static String excerpt(String marked, int contextChars) {
        if (marked == null) {
            return null;
        }
        int firstStart = marked.indexOf(START_MARKER);
        if (firstStart < 0) {
            int cut = contextChars * 2;
            if (marked.length() <= cut) {
                return marked;
            }
            return marked.substring(0, cut) + "\u2026";
        }

        int firstEnd = marked.indexOf(END_MARKER, firstStart);
        int windowStart = Math.max(0, firstStart - contextChars);
        int windowEnd = firstEnd < 0
                ? marked.length()
                : Math.min(marked.length(), firstEnd + END_MARKER.length() + contextChars);

        StringBuilder sb = new StringBuilder();
        if (windowStart > 0) {
            sb.append("\u2026");
        }
        sb.append(marked, windowStart, windowEnd);
        if (windowEnd < marked.length()) {
            sb.append("\u2026");
        }
        return sb.toString();
    }
}
