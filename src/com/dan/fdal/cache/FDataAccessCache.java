package com.dan.fdal.cache;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Generischer Read-Through-Cache mit Ablaufzeit (TTL) für teure DAO-Aufrufe
 * (z.&nbsp;B. {@code ColorAdminDAO.findPaletteByName()}, {@code loadLayerColorMap()}),
 * die beim Rendering (Heatmaps, Layer-Panels) oft wiederholt mit denselben
 * Schlüsseln aufgerufen werden.
 *
 * <p><b>Nicht invasiv:</b> Diese Klasse ändert kein bestehendes DAO. Ein DAO
 * cacht seine eigenen Methoden, indem es intern ein oder mehrere
 * {@code FDataAccessCache}-Felder hält und {@link #get(Object, FCacheLoader)}
 * um den echten Datenbankzugriff legt (siehe {@code CachingColorAdminDAO} als
 * Referenzimplementierung).</p>
 *
 * <pre>{@code
 * private final FDataAccessCache<String, PaletteDTO> paletteCache =
 *         new FDataAccessCache<String, PaletteDTO>();
 *
 * public PaletteDTO findPaletteByName(final String name) {
 *     return paletteCache.get(name, new FCacheLoader<String, PaletteDTO>() {
 *         public PaletteDTO load(String key) { return super.findPaletteByName(key); }
 *     });
 * }
 * }</pre>
 *
 * <p>Thread-sicher über {@link ConcurrentHashMap}; TTL &le; 0 bedeutet
 * "nie ablaufen" (nur manuelles {@link #invalidate(Object)}/{@link #invalidateAll()}).</p>
 *
 * @param <K> Schlüsseltyp (z.&nbsp;B. Farbname, Layer-Name, Paletten-Name)
 * @param <V> Werttyp (z.&nbsp;B. {@code ColorDTO}, {@code PaletteDTO}, {@code Map<String,Color>})
 * @author com.dan
 */
public final class FDataAccessCache<K, V> {

    private static final long DEFAULT_TTL_MS = 300_000L; // 5 Minuten

    private static final class Entry<V> {
        final V value;
        final long expiresAtMs; // <= 0 bedeutet: läuft nie ab

        Entry(V value, long expiresAtMs) {
            this.value = value;
            this.expiresAtMs = expiresAtMs;
        }

        boolean isExpired(long now) {
            return expiresAtMs > 0L && now >= expiresAtMs;
        }
    }

    private final ConcurrentHashMap<K, Entry<V>> entries = new ConcurrentHashMap<K, Entry<V>>();
    private volatile long timeToLiveMs;

    /** Cache mit Standard-TTL von 5 Minuten. */
    public FDataAccessCache() {
        this(DEFAULT_TTL_MS);
    }

    /**
     * @param timeToLiveMs Ablaufzeit je Eintrag in ms; &le; 0 = läuft nie automatisch ab
     */
    public FDataAccessCache(long timeToLiveMs) {
        this.timeToLiveMs = timeToLiveMs;
    }

    public long getTimeToLiveMs() {
        return timeToLiveMs;
    }

    /** Ändert die TTL für künftig geschriebene Einträge (bestehende Einträge behalten ihre alte Ablaufzeit). */
    public void setTimeToLiveMs(long timeToLiveMs) {
        this.timeToLiveMs = timeToLiveMs;
    }

    /**
     * Liefert den gecachten Wert zu {@code key}, oder lädt ihn bei Cache-Miss
     * bzw. abgelaufenem Eintrag über {@code loader} nach und cacht ihn erneut.
     *
     * @param key    Cache-Schlüssel (nicht {@code null})
     * @param loader wird nur bei Miss/Ablauf aufgerufen
     * @return der (gecachte oder frisch geladene) Wert
     */
    public V get(K key, FCacheLoader<K, V> loader) {
        long now = System.currentTimeMillis();
        Entry<V> e = entries.get(key);
        if (e != null && !e.isExpired(now)) {
            return e.value;
        }
        V value = loader.load(key);
        long expiresAt = (timeToLiveMs <= 0L) ? 0L : now + timeToLiveMs;
        entries.put(key, new Entry<V>(value, expiresAt));
        return value;
    }

    /** Entfernt genau einen Eintrag (z.&nbsp;B. nach einem gezielten Schreibzugriff). */
    public void invalidate(K key) {
        entries.remove(key);
    }

    /** Leert den gesamten Cache (z.&nbsp;B. nach Stammdaten-Import oder Theme-Wechsel). */
    public void invalidateAll() {
        entries.clear();
    }

    /** Anzahl aktuell gehaltener Einträge (inkl. bereits abgelaufener, noch nicht bereinigter). */
    public int size() {
        return entries.size();
    }
}
