package com.dan.fcodeeditor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Regelbasierter JSON-Lexer. Unterscheidet Objekt-Schlüssel (String direkt
 * gefolgt von {@code :}) von String-Werten, damit beide unterschiedlich
 * eingefärbt werden können.
 */
public final class FJsonTokenizer implements FSyntaxTokenizer {

    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "(?<STRING>\"([^\"\\\\]|\\\\.)*\")"
          + "|(?<NUMBER>-?\\b\\d+(\\.\\d+)?([eE][+-]?\\d+)?\\b)"
          + "|(?<KEYWORD>\\b(true|false|null)\\b)"
          + "|(?<PUNCT>[{}\\[\\]:,])");

    @Override
    public List<FToken> tokenize(String text) {
        List<FToken> tokens = new ArrayList<>();
        if (text == null || text.isEmpty()) return tokens;
        Matcher m = TOKEN_PATTERN.matcher(text);
        while (m.find()) {
            if (m.group("STRING") != null) {
                FTokenType type = isFollowedByColon(text, m.end()) ? FTokenType.KEY : FTokenType.STRING;
                tokens.add(new FToken(m.start(), m.end(), type));
            } else if (m.group("NUMBER") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.NUMBER));
            } else if (m.group("KEYWORD") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.KEYWORD));
            } else if (m.group("PUNCT") != null) {
                tokens.add(new FToken(m.start(), m.end(), FTokenType.PUNCTUATION));
            }
        }
        return tokens;
    }

    private static boolean isFollowedByColon(String text, int fromIndex) {
        int i = fromIndex;
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) i++;
        return i < text.length() && text.charAt(i) == ':';
    }
}
