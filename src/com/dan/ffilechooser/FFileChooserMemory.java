package com.dan.ffilechooser;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Was sich {@link FFileChooser} merkt: den letzten Ordner je Zweck, die zuletzt benutzten Ordner, die Größe des
 * Fensters und die Schalter (Vorschau, Verstecktes). Ohne Zutun gilt das für die Sitzung
 * ({@link #session()}); eine Anwendung hängt mit {@link FFileChooser#setMemory(FFileChooserMemory)} ihren eigenen
 * Speicher ein – eine Properties-Datei, {@code java.util.prefs}, was sie schon hat.
 *
 * <p>Schlüssel und Werte sind kurze Texte ohne Zeilenwechsel; die Schlüssel beginnen mit
 * {@code ffilechooser.}. Beide Methoden werden auf dem EDT gerufen und dürfen nichts werfen.</p>
 */
public interface FFileChooserMemory {

    /** Der gemerkte Wert oder {@code null}. */
    String get(String key);

    /** Merkt einen Wert; {@code null} vergisst ihn. */
    void put(String key, String value);

    /** Ein Speicher, der mit dem Programm endet. */
    static FFileChooserMemory session() {
        return new FFileChooserMemory() {
            private final Map<String, String> werte = new ConcurrentHashMap<>();

            @Override
            public String get(String key) {
                return werte.get(key);
            }

            @Override
            public void put(String key, String value) {
                if (value == null) {
                    werte.remove(key);
                } else {
                    werte.put(key, value);
                }
            }
        };
    }
}
