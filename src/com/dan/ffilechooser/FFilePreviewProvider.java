package com.dan.ffilechooser;

import java.io.File;

/**
 * Eine eigene Vorschau für {@link FFileChooser}: Die Anwendung zeigt, was sie besser lesen kann als die
 * eingebaute Vorschau (Bilder über {@code ImageIO}, Textanfang) – etwa PDF, Ton oder ein eigenes Format.
 * Angemeldet wird mit {@link FFileChooser#addPreviewProvider(FFilePreviewProvider)}; gefragt wird vor der
 * eingebauten Vorschau, in der Reihenfolge der Anmeldung.
 */
@FunctionalInterface
public interface FFilePreviewProvider {

    /**
     * Wird <b>nicht</b> auf dem EDT gerufen und darf dauern; der Dialog verwirft das Ergebnis, wenn inzwischen
     * etwas anderes gewählt ist.
     *
     * @param file      eine Datei, kein Ordner
     * @param maxWidth  so breit darf ein Bild höchstens sein
     * @param maxHeight so hoch darf ein Bild höchstens sein
     * @return die Vorschau, oder {@code null}, wenn diese Datei nicht die eigene Sache ist
     * @throws Exception dann zeigt der Dialog nur die Eckdaten
     */
    FFilePreview preview(File file, int maxWidth, int maxHeight) throws Exception;
}
