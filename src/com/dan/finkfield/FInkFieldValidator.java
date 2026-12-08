package com.dan.finkfield;

import java.util.regex.Pattern;

/**
 * Pruefvertrag fuer {@link FInkField}.
 *
 * <p>Ein Validator bekommt den aktuellen Feldinhalt und liefert entweder
 * {@code null} (Eingabe in Ordnung) oder eine Fehlermeldung. Schlaegt die
 * Pruefung fehl, laesst {@code FInkField} die Tinte rot aufwallen und wieder
 * abkuehlen.</p>
 *
 * <p>Die statischen Fabrikmethoden decken die haeufigsten Faelle ab und lassen
 * sich mit {@link #all(FInkFieldValidator...)} verketten.</p>
 *
 * <pre>
 * field.setValidator(FInkFieldValidator.all(
 *         FInkFieldValidator.notEmpty("Pflichtfeld"),
 *         FInkFieldValidator.email()));
 * </pre>
 *
 * @author com.dan
 */
public interface FInkFieldValidator {

    /**
     * Prueft den Text.
     *
     * @param text aktueller Feldinhalt, nie {@code null}
     * @return {@code null} bei gueltiger Eingabe, sonst die Fehlermeldung
     */
    String validate(String text);

    // =========================================================================
    //  Fabrikmethoden (Java 8: statische Interface-Methoden sind erlaubt)
    // =========================================================================

    /** Feld darf nicht leer sein (Leerzeichen zaehlen nicht als Inhalt). */
    static FInkFieldValidator notEmpty(final String message) {
        return new FInkFieldValidator() {
            @Override public String validate(String text) {
                return (text == null || text.trim().isEmpty()) ? message : null;
            }
        };
    }

    /** Mindestlaenge, Leerzeichen am Rand werden abgeschnitten. */
    static FInkFieldValidator minLength(final int min, final String message) {
        return new FInkFieldValidator() {
            @Override public String validate(String text) {
                String t = text == null ? "" : text.trim();
                return t.length() < min ? message : null;
            }
        };
    }

    /** Hoechstlaenge, Leerzeichen am Rand werden abgeschnitten. */
    static FInkFieldValidator maxLength(final int max, final String message) {
        return new FInkFieldValidator() {
            @Override public String validate(String text) {
                String t = text == null ? "" : text.trim();
                return t.length() > max ? message : null;
            }
        };
    }

    /** Regulaerer Ausdruck; leerer Text gilt als gueltig (mit notEmpty kombinieren). */
    static FInkFieldValidator regex(final String pattern, final String message) {
        final Pattern p = Pattern.compile(pattern);
        return new FInkFieldValidator() {
            @Override public String validate(String text) {
                String t = text == null ? "" : text.trim();
                if (t.isEmpty()) {
                    return null;
                }
                return p.matcher(t).matches() ? null : message;
            }
        };
    }

    /** Pragmatische E-Mail-Pruefung. */
    static FInkFieldValidator email() {
        return regex("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+", "Keine gueltige E-Mail-Adresse");
    }

    /** Ganzzahl innerhalb eines Bereichs; leerer Text gilt als gueltig. */
    static FInkFieldValidator intRange(final int min, final int max, final String message) {
        return new FInkFieldValidator() {
            @Override public String validate(String text) {
                String t = text == null ? "" : text.trim();
                if (t.isEmpty()) {
                    return null;
                }
                try {
                    int v = Integer.parseInt(t);
                    return (v < min || v > max) ? message : null;
                } catch (NumberFormatException ex) {
                    return message;
                }
            }
        };
    }

    /** Nur Ziffern; leerer Text gilt als gueltig. */
    static FInkFieldValidator digitsOnly(final String message) {
        return regex("\\d+", message);
    }

    /**
     * Verkettet mehrere Validatoren. Die erste fehlschlagende Pruefung
     * bestimmt die Meldung.
     */
    static FInkFieldValidator all(final FInkFieldValidator... validators) {
        return new FInkFieldValidator() {
            @Override public String validate(String text) {
                if (validators == null) {
                    return null;
                }
                for (int i = 0; i < validators.length; i++) {
                    FInkFieldValidator v = validators[i];
                    if (v == null) {
                        continue;
                    }
                    String msg = v.validate(text);
                    if (msg != null) {
                        return msg;
                    }
                }
                return null;
            }
        };
    }
}
