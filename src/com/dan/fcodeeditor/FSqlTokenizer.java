package com.dan.fcodeeditor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Regelbasierter Lexer für SQL/PLSQL im Oracle-Dialekt (SELECT/PLSQL-Blöcke,
 * SDO_GEOMETRY-typische Bezeichner). Erkennt Kommentare, String-Literale
 * (inkl. {@code ''}-Escape), Zahlen, Schlüsselwörter, Operatoren und
 * Interpunktion über ein einziges alternierendes Regex mit benannten Gruppen.
 */
public final class FSqlTokenizer implements FSyntaxTokenizer {

    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList(
            "SELECT", "INSERT", "UPDATE", "DELETE", "MERGE", "FROM", "WHERE", "INTO", "VALUES", "SET",
            "JOIN", "INNER", "LEFT", "RIGHT", "OUTER", "FULL", "ON", "USING", "MATCHED",
            "GROUP", "BY", "ORDER", "HAVING", "PARTITION", "OVER",
            "AND", "OR", "NOT", "NULL", "IS", "IN", "EXISTS", "BETWEEN", "LIKE", "AS", "DISTINCT",
            "UNION", "ALL", "MINUS", "INTERSECT",
            "CREATE", "REPLACE", "ALTER", "DROP", "TABLE", "VIEW", "INDEX", "SEQUENCE",
            "PROCEDURE", "FUNCTION", "PACKAGE", "BODY", "TRIGGER", "TYPE",
            "ADD", "MODIFY", "CONSTRAINT", "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "CHECK",
            "DEFAULT", "UNIQUE", "GRANT", "REVOKE", "SYNONYM", "PUBLIC",
            "BEGIN", "END", "DECLARE", "EXCEPTION", "WHEN", "THEN", "ELSE", "ELSIF", "IF",
            "LOOP", "WHILE", "FOR", "EXIT", "RETURN", "CONTINUE", "CASE",
            "VARCHAR2", "NUMBER", "DATE", "TIMESTAMP", "CLOB", "BLOB", "BOOLEAN", "INTEGER", "CHAR",
            "SYSDATE", "DUAL", "ROWNUM", "ROWID", "LEVEL", "PRIOR", "CONNECT", "START",
            "NVL", "NVL2", "COALESCE", "CAST", "COMMIT", "ROLLBACK", "SAVEPOINT", "TRANSACTION",
            "SDO_GEOMETRY", "SDO_ELEM_INFO_ARRAY", "SDO_ORDINATE_ARRAY", "SRID",
            "PDBORCL", "ORCLPDB", "DUAL_TABLE"
    ));

    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "(?<COMMENT>--[^\\n]*|/\\*.*?\\*/)"
          + "|(?<STRING>'([^']|'')*')"
          + "|(?<NUMBER>\\b\\d+(\\.\\d+)?\\b)"
          + "|(?<WORD>\\b[A-Za-z_][A-Za-z0-9_$#]*\\b)"
          + "|(?<OPERATOR>:=|=>|<=|>=|<>|!=|\\|\\||[=<>+\\-*/%])"
          + "|(?<PUNCT>[(),.;])",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    @Override
    public List<FToken> tokenize(String text) {
        List<FToken> tokens = new ArrayList<>();
        if (text == null || text.isEmpty()) return tokens;
        Matcher m = TOKEN_PATTERN.matcher(text);
        while (m.find()) {
            if (m.group("COMMENT") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.COMMENT));
            } else if (m.group("STRING") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.STRING));
            } else if (m.group("NUMBER") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.NUMBER));
            } else if (m.group("WORD") != null) {
                String word = m.group("WORD");
                if (KEYWORDS.contains(word.toUpperCase())) {
                    tokens.add(new FToken(m.start(), m.end(), FTokenType.KEYWORD));
                }
                // Nicht-Schlüsselwort-Bezeichner bleiben PLAIN (kein Token nötig).
            } else if (m.group("OPERATOR") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.OPERATOR));
            } else if (m.group("PUNCT") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.PUNCTUATION));
            }
        }
        return tokens;
    }
}
