package com.dan.fcodeeditor;

/**
 * Feste Auswahlmenge unterstützter Sprachen. Jede Konstante trägt ihren
 * {@link FSyntaxTokenizer} — Palette-tauglich als Dropdown in NetBeans.
 */
public enum FCodeLanguage {

    SQL("SQL / PL-SQL", new FSqlTokenizer()),
    JSON("JSON", new FJsonTokenizer()),
    PROPERTIES("Properties / Config", new FPropertiesTokenizer()),
    PLAIN_TEXT("Reiner Text", new FPlainTokenizer());

    private final String label;
    private final FSyntaxTokenizer tokenizer;

    FCodeLanguage(String label, FSyntaxTokenizer tokenizer) {
        this.label = label;
        this.tokenizer = tokenizer;
    }

    public String getLabel() { return label; }
    public FSyntaxTokenizer getTokenizer() { return tokenizer; }
}
