package com.dan.fdal.cache;

/**
 * Lädt den Wert für einen Cache-Schlüssel bei einem Cache-Miss.
 * Typischerweise ein DAO-Aufruf, der ohne Cache jedes Mal zur Datenbank ginge.
 *
 * @param <K> Schlüsseltyp
 * @param <V> Werttyp
 * @author com.dan
 */
public interface FCacheLoader<K, V> {
    V load(K key);
}
