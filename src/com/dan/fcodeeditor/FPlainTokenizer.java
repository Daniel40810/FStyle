package com.dan.fcodeeditor;

import java.util.Collections;
import java.util.List;

/** No-Op-Lexer: keine Hervorhebung, schnellster Pfad für reinen Text. */
public final class FPlainTokenizer implements FSyntaxTokenizer {
    @Override
    public List<FToken> tokenize(String text) {
        return Collections.emptyList();
    }
}
