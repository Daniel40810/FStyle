package com.dan.fdal.testing;

import com.dan.fdal.FParams;
import com.dan.fdal.FRowMapper;
import com.dan.fdal.FSql;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link FSql}-Test-Stub für JUnit-Tests von {@code FRepository}-Unterklassen
 * &mdash; ohne echte Datenbank/Docker-Oracle.
 *
 * <p>Zeichnet jeden Aufruf (generiertes SQL + gebundene Parameter) auf und
 * liefert vorher hinterlegte Antworten. Nicht gestubbte Aufrufe liefern
 * neutrale Defaults (leere Liste, {@code null}, {@code 0}) statt eine
 * Exception zu werfen &mdash; ein Test, der nur einen Teilaspekt prüft, muss
 * nicht jeden Aufruf explizit stubben.</p>
 *
 * <p><b>Matching:</b> Stubs werden zuerst per exaktem SQL-String gesucht,
 * sonst per Teilstring-Enthaltensein (praktisch, um nur auf {@code "FROM PRODUCTS"}
 * statt auf das volle generierte SQL zu matchen).</p>
 *
 * <pre>{@code
 * MockFSql mock = new MockFSql();
 * mock.stubQueryOne("FROM PRODUCTS WHERE PRODUCT_ID", new Product(1, "Test"));
 *
 * ProductRepository repo = new ProductRepository(mock);
 * Product p = repo.findById(1);
 *
 * assertEquals(1, mock.callCount());
 * assertEquals(Integer.valueOf(1), mock.lastCall().params.get(1));  // gebundener Parameter
 * assertTrue(mock.getCapturedSql().get(0).contains("PRODUCT_ID = ?"));
 * }</pre>
 *
 * @author com.dan
 */
public final class MockFSql implements FSql {

    /** Ein aufgezeichneter Aufruf: generiertes SQL + über {@link FParams} gebundene Werte. */
    public static final class Call {
        public final String sql;
        public final Map<Integer, Object> params;

        Call(String sql, Map<Integer, Object> params) {
            this.sql = sql;
            this.params = params;
        }

        @Override
        public String toString() {
            return sql + " " + params;
        }
    }

    private final List<Call> calls = new ArrayList<Call>();

    private final Map<String, List<?>> stubbedLists = new LinkedHashMap<String, List<?>>();
    private final Map<String, Object> stubbedOnes = new LinkedHashMap<String, Object>();
    private final Map<String, Integer> stubbedUpdateCounts = new LinkedHashMap<String, Integer>();
    private final Map<String, int[]> stubbedBatchResults = new LinkedHashMap<String, int[]>();
    private final Map<String, Object> stubbedKeys = new LinkedHashMap<String, Object>();

    // -------------------------------------------------------- Stubbing

    /** Hinterlegt das Ergebnis für {@code queryList(...)}-Aufrufe, deren SQL {@code sqlOrFragment} matcht. */
    public MockFSql stubQueryList(String sqlOrFragment, List<?> rows) {
        stubbedLists.put(sqlOrFragment, rows);
        return this;
    }

    /** Hinterlegt das Ergebnis für {@code queryOne(...)}-Aufrufe, deren SQL {@code sqlOrFragment} matcht. */
    public MockFSql stubQueryOne(String sqlOrFragment, Object value) {
        stubbedOnes.put(sqlOrFragment, value);
        return this;
    }

    /** Hinterlegt den Rückgabewert (Zeilenanzahl) für {@code update(...)}-Aufrufe. */
    public MockFSql stubUpdateCount(String sqlOrFragment, int affectedRows) {
        stubbedUpdateCounts.put(sqlOrFragment, affectedRows);
        return this;
    }

    /** Hinterlegt das Ergebnis-Array für {@code batch(...)}-Aufrufe. */
    public MockFSql stubBatchResult(String sqlOrFragment, int[] perRowResult) {
        stubbedBatchResults.put(sqlOrFragment, perRowResult);
        return this;
    }

    /** Hinterlegt den generierten Schlüssel für {@code updateAndReturnKey(...)}-Aufrufe. */
    public MockFSql stubGeneratedKey(String sqlOrFragment, Object key) {
        stubbedKeys.put(sqlOrFragment, key);
        return this;
    }

    // -------------------------------------------------------- FSql

    @Override
    public <T> List<T> queryList(String sql, FParams binder, FRowMapper<T> mapper) {
        record(sql, binder);
        List<?> stubbed = lookup(stubbedLists, sql);
        @SuppressWarnings("unchecked")
        List<T> result = (List<T>) stubbed;
        return result != null ? result : new ArrayList<T>();
    }

    @Override
    public <T> T queryOne(String sql, FParams binder, FRowMapper<T> mapper) {
        record(sql, binder);
        @SuppressWarnings("unchecked")
        T result = (T) lookup(stubbedOnes, sql);
        return result;
    }

    @Override
    public int update(String sql, FParams binder) {
        record(sql, binder);
        Integer n = lookup(stubbedUpdateCounts, sql);
        return n != null ? n : 0;
    }

    @Override
    public int[] batch(String sql, List<FParams> rows) {
        for (FParams p : rows) {
            record(sql, p);
        }
        int[] stubbed = lookup(stubbedBatchResults, sql);
        return stubbed != null ? stubbed : new int[rows.size()];
    }

    @Override
    public Object updateAndReturnKey(String sql, FParams binder, String keyColumn) {
        record(sql, binder);
        return lookup(stubbedKeys, sql);
    }

    // -------------------------------------------------------- Aufzeichnung / Abfrage

    /** Alle bisher aufgezeichneten Aufrufe, in Reihenfolge. */
    public List<Call> getCalls() {
        return calls;
    }

    /** Nur die generierten SQL-Strings, in Reihenfolge (Kurzform von {@link #getCalls()}). */
    public List<String> getCapturedSql() {
        List<String> out = new ArrayList<String>(calls.size());
        for (Call c : calls) {
            out.add(c.sql);
        }
        return out;
    }

    public int callCount() {
        return calls.size();
    }

    /** Letzter Aufruf, oder {@code null} wenn noch keiner erfolgte. */
    public Call lastCall() {
        return calls.isEmpty() ? null : calls.get(calls.size() - 1);
    }

    /** Setzt nur die Aufzeichnung zurück (Stubs bleiben erhalten) — nützlich zwischen Testphasen. */
    public void resetCalls() {
        calls.clear();
    }

    private void record(String sql, FParams binder) {
        calls.add(new Call(sql, captureParams(binder)));
    }

    private static <V> V lookup(Map<String, V> stubs, String sql) {
        V exact = stubs.get(sql);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, V> e : stubs.entrySet()) {
            if (sql.contains(e.getKey())) {
                return e.getValue();
            }
        }
        return null;
    }

    // -------------------------------------------------------- Parameter-Erfassung

    /**
     * Führt {@code binder.bind(...)} gegen einen dynamischen {@link PreparedStatement}-Proxy
     * aus und erfasst dabei jeden {@code setXxx(index, wert)}-Aufruf als
     * {@code index -> wert}-Eintrag. Da {@link PreparedStatement} ein Interface ist,
     * genügt {@link Proxy} &mdash; keine echte JDBC-Implementierung nötig.
     */
    private static Map<Integer, Object> captureParams(FParams binder) {
        final Map<Integer, Object> out = new LinkedHashMap<Integer, Object>();
        if (binder == null) {
            return out;
        }
        PreparedStatement proxy = (PreparedStatement) Proxy.newProxyInstance(
                MockFSql.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object p, Method m, Object[] args) {
                        String name = m.getName();
                        if (name.startsWith("set") && args != null && args.length >= 2
                                && args[0] instanceof Integer) {
                            out.put((Integer) args[0], args[1]);
                            return null;
                        }
                        Class<?> rt = m.getReturnType();
                        if (rt == boolean.class) return Boolean.FALSE;
                        if (rt == int.class)     return 0;
                        if (rt == long.class)    return 0L;
                        return null;
                    }
                });
        try {
            binder.bind(proxy);
        } catch (SQLException e) {
            throw new RuntimeException("MockFSql: Fehler beim Erfassen der Parameter", e);
        }
        return out;
    }
}
