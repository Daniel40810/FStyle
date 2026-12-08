package com.dan.fcodeeditor;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeilenbasierter Lexer für {@code .properties}-artige Konfigsdateien:
 * {@code # }/{@code ! }-Kommentarzeilen, {@code schlüssel=wert} bzw.
 * {@code schlüssel: wert}. Bewusst kein Escape-Parser (reicht für
 * Config-Editor-Zwecke) — der erste unescapte {@code =} oder {@code :} trennt.
 */
public final class FPropertiesTokenizer implements FSyntaxTokenizer {

    @Override
    public List<FToken> tokenize(String text) {
        List<FToken> tokens = new ArrayList<>();
        if (text == null || text.isEmpty()) return tokens;

        int lineStart = 0;
        int len = text.length();
        while (lineStart <= len) {
            int nl = text.indexOf('\n', lineStart);
            int lineEnd = (nl == -1) ? len : nl;
            tokenizeLine(text, lineStart, lineEnd, tokens);
            if (nl == -1) break;
            lineStart = nl + 1;
        }
        return tokens;
    }

    private void tokenizeLine(String text, int start, int end, List<FToken> tokens) {
        if (start >= end) return;
        int i = start;
        while (i < end && Character.isWhitespace(text.charAt(i))) i++;
        if (i >= end) return;

        char first = text.charAt(i);
        if (first == '#' || first == '!') {
            tokens.add(new FToken(i, end, FTokenType.COMMENT));
            return;
        }

        int sep = -1;
        for (int j = i; j < end; j++) {
            char c = text.charAt(j);
            if ((c == '=' || c == ':') && text.charAt(j - 1) != '\\') {
                sep = j;
                break;
            }
        }
        if (sep == -1) {
            return; // keine erkennbare Zuweisung -> Zeile bleibt PLAIN
        }
        tokens.add(new FToken(i, sep, FTokenType.KEY));
        tokens.add(new FToken(sep, sep + 1, FTokenType.OPERATOR));
        int valStart = sep + 1;
        if (valStart < end) {
            tokens.add(new FToken(valStart, end, FTokenType.STRING));
        }
    }
}
