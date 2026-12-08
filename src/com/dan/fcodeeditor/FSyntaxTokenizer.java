package com.dan.fcodeeditor;

import java.util.List;

/**
 * Einfacher (nicht-grammatikbasierter) Lexer: zerlegt Text in {@link FToken}s.
 * Text-Abschnitte, für die kein Token zurückgegeben wird, gelten implizit als
 * {@link FTokenType#PLAIN} — Implementierungen müssen also nur die
 * hervorzuhebenden Spannen liefern, keine vollständige Zerlegung.
 * <p>
 * Kein Grammatik-/AST-Parser — für Query-Builder- und Config-Editor-Texte
 * (kurze bis mittlere Länge) reicht ein regelbasierter Lexer; volle
 * Fehlertoleranz gegenüber ungültiger Syntax ist ausdrücklich gefordert
 * (der Editor muss auch halb getippten Code einfärben können, ohne zu werfen).
 */
public interface FSyntaxTokenizer {
    List<FToken> tokenize(String text);
}
