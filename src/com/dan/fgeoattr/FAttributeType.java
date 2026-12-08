package com.dan.fgeoattr;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Typ eines Feature-Attributs — bestimmt Validierung und Anzeigehinweis.
 * Werte werden intern immer als String gehalten (wie in
 * {@code FGeoFeature.getAttributes()}), der Typ prüft nur die Form.
 */
public enum FAttributeType {

    STRING("Text") {
        @Override
        public boolean isValid(String value) {
            return true;
        }
    },
    INTEGER("Ganzzahl") {
        @Override
        public boolean isValid(String value) {
            if (isBlank(value)) {
                return true;
            }
            try {
                Long.parseLong(value.trim());
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    },
    DOUBLE("Dezimalzahl") {
        @Override
        public boolean isValid(String value) {
            if (isBlank(value)) {
                return true;
            }
            try {
                Double.parseDouble(value.trim().replace(',', '.'));
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    },
    BOOLEAN("Ja/Nein") {
        @Override
        public boolean isValid(String value) {
            if (isBlank(value)) {
                return true;
            }
            String v = value.trim().toLowerCase();
            return v.equals("true") || v.equals("false") || v.equals("ja") || v.equals("nein")
                    || v.equals("1") || v.equals("0");
        }
    },
    DATE("Datum (ISO)") {
        @Override
        public boolean isValid(String value) {
            if (isBlank(value)) {
                return true;
            }
            try {
                LocalDate.parse(value.trim());
                return true;
            } catch (DateTimeParseException e) {
                return false;
            }
        }
    };

    private final String label;

    FAttributeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Prüft die Form des Wertes. Leere Werte sind hier immer gültig — Pflichtfelder prüft {@link FAttributeField}. */
    public abstract boolean isValid(String value);

    static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Case-insensitive Suche per name(); null wenn unbekannt. */
    public static FAttributeType find(String name) {
        if (name == null) {
            return null;
        }
        for (FAttributeType t : values()) {
            if (t.name().equalsIgnoreCase(name)) {
                return t;
            }
        }
        return null;
    }
}
