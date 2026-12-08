package com.dan.fdetailpanel;

/**
 * Wandelt zwischen Modellwert und Anzeige-/Eingabetext.
 * Der {@link FDetailPanel}-Inline-Editor nutzt {@code fromDisplay} beim Commit;
 * wirft die Methode eine Exception, gilt die Eingabe als ungültig (Wiggle).
 */
public interface FFieldConverter {

    /** Modellwert → Anzeigetext. */
    String toDisplay(Object value);

    /** Eingabetext → Modellwert. Darf bei ungültiger Eingabe werfen. */
    Object fromDisplay(String text);

    /** Standard: toString() / Identität (String). */
    FFieldConverter DEFAULT = new FFieldConverter() {
        @Override public String toDisplay(Object value) {
            return value == null ? "" : String.valueOf(value);
        }
        @Override public Object fromDisplay(String text) {
            return text;
        }
    };
}
