package com.dan.fcodeeditor;

/**
 * Feste Kategorien für eingefärbte Code-Tokens. Jede Kategorie bekommt in
 * {@link FCodeEditorStyler} eine eigene Farbe.
 */
public enum FTokenType {
    KEYWORD,
    STRING,
    NUMBER,
    COMMENT,
    OPERATOR,
    PUNCTUATION,
    /** Schlüssel in JSON/.properties (vor ':' bzw. '='). */
    KEY,
    /** Über {@code FCodeEditor.setCustomKeywords(...)} eingefärbte Schema-/Bezeichnernamen. */
    CUSTOM,
    /** Unformatierter Text (Default). */
    PLAIN
}
