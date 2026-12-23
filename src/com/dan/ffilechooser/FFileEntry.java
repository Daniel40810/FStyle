package com.dan.ffilechooser;

import java.io.File;

/**
 * Eine Zeile der Dateiliste: alles, was die Liste zeigt und wonach sie sortiert, einmal im Hintergrund gelesen.
 *
 * @param name     wie der Eintrag heißt (bei Laufwerken der Name, den das System nennt)
 * @param modified letzte Änderung in Millisekunden oder 0
 * @param type     Art in Worten: „Ordner“, „SQL-Skript“, „PNG-Bild“, „Laufwerk“
 */
record FFileEntry(File file, String name, boolean directory, boolean drive, long size, long modified,
        boolean hidden, String type, FFileKind kind) {

    @Override
    public String toString() {
        return name;
    }
}
