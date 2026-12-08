package com.dan.fdal;

import com.dan.fdal.cache.FCacheLoader;
import com.dan.fdal.cache.FDataAccessCache;
import com.dan.fdal.color.CachingColorAdminDAO;
import com.dan.fdal.color.ColorAdminDAO;
import com.dan.fdal.color.ConnectionProvider;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

public class CacheSmokeTest {

    static int checks = 0;
    static void assertTrue(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FEHLGESCHLAGEN: " + label);
        System.out.println("OK: " + label);
    }

    public static void main(String[] args) throws Exception {

        // ---------- 1) FDataAccessCache: Kernvertrag isoliert ----------
        final AtomicInteger loadCalls = new AtomicInteger(0);
        FDataAccessCache<String, String> cache = new FDataAccessCache<String, String>(50L); // 50ms TTL

        FCacheLoader<String, String> countingLoader = new FCacheLoader<String, String>() {
            @Override public String load(String key) {
                loadCalls.incrementAndGet();
                return "value-for-" + key;
            }
        };

        String v1 = cache.get("a", countingLoader);
        String v2 = cache.get("a", countingLoader);
        assertTrue(v1.equals("value-for-a") && v2.equals("value-for-a"), "Cache: gleicher Wert bei Hit");
        assertTrue(loadCalls.get() == 1, "Cache: Loader nur 1x aufgerufen bei wiederholtem Hit (war: " + loadCalls.get() + ")");

        cache.get("b", countingLoader);
        assertTrue(loadCalls.get() == 2, "Cache: neuer Key => neuer Loader-Call");
        assertTrue(cache.size() == 2, "Cache: 2 Einträge nach a+b");

        cache.invalidate("a");
        assertTrue(cache.size() == 1, "Cache: invalidate(a) entfernt genau einen Eintrag");
        cache.get("a", countingLoader);
        assertTrue(loadCalls.get() == 3, "Cache: nach invalidate erneuter Loader-Call für a");

        // TTL-Ablauf
        Thread.sleep(80);
        cache.get("b", countingLoader);
        assertTrue(loadCalls.get() == 4, "Cache: nach TTL-Ablauf erneuter Loader-Call fuer b");

        cache.invalidateAll();
        assertTrue(cache.size() == 0, "Cache: invalidateAll leert komplett");

        // ---------- 2) CachingColorAdminDAO: Integration via Stub-Connection ----------
        // Kein echtes Oracle in der Sandbox erreichbar -> Verbindung wirft absichtlich,
        // damit wir zaehlen koennen, wie oft *ueberhaupt* eine Verbindung angefragt wird.
        final AtomicInteger connectionRequests = new AtomicInteger(0);
        ConnectionProvider throwingProvider = new ConnectionProvider() {
            @Override public Connection getConnection() throws SQLException {
                connectionRequests.incrementAndGet();
                throw new SQLException("Stub: keine echte DB in der Sandbox");
            }
        };

        ColorAdminDAO plainDao = new ColorAdminDAO(throwingProvider);
        int failuresPlain = 0;
        for (int i = 0; i < 3; i++) {
            try { plainDao.findColorByName("ForestGreen"); }
            catch (Exception e) { failuresPlain++; }
        }
        assertTrue(connectionRequests.get() == 3, "Ungecachtes DAO: 3 Aufrufe = 3 Verbindungsversuche (war: " + connectionRequests.get() + ")");
        assertTrue(failuresPlain == 3, "Ungecachtes DAO: alle 3 Aufrufe schlagen wie erwartet fehl (Stub)");

        connectionRequests.set(0);
        CachingColorAdminDAO cachingDao = new CachingColorAdminDAO(throwingProvider);
        // Cache speichert nur ERFOLGREICHE Werte; bei Exceptions wird nichts gecacht,
        // also erwarten wir hier weiterhin 3 Verbindungsversuche (korrektes Fehlverhalten:
        // kein "false positive" Caching von Fehlern).
        int failuresCaching = 0;
        for (int i = 0; i < 3; i++) {
            try { cachingDao.findColorByName("ForestGreen"); }
            catch (Exception e) { failuresCaching++; }
        }
        assertTrue(connectionRequests.get() == 3, "CachingDAO bei Exceptions: kein falsches Caching von Fehlern (3 Versuche, war: " + connectionRequests.get() + ")");
        assertTrue(failuresCaching == 3, "CachingDAO: Exceptions werden weiterhin korrekt durchgereicht");

        // invalidateAllCaches()/setCacheTimeToLiveMs() muessen ohne Fehler aufrufbar sein
        cachingDao.setCacheTimeToLiveMs(60000L);
        cachingDao.invalidateAllCaches();
        assertTrue(true, "CachingDAO: Cache-Verwaltungsmethoden aufrufbar");

        System.out.println("ALLE CHECKS BESTANDEN (" + checks + " von " + checks + ")");
    }
}
