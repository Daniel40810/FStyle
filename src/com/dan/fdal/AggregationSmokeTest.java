package com.dan.fdal;

import com.dan.fdal.FAbstractRepository;
import com.dan.fdal.FAggregation;
import com.dan.fdal.FColumn;
import com.dan.fdal.FOracleRepository;
import com.dan.fdal.FParams;
import com.dan.fdal.FRowMapper;
import com.dan.fdal.FSql;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class AggregationSmokeTest {

    static int checks = 0;
    static void assertTrue(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FEHLGESCHLAGEN: " + label);
        System.out.println("OK: " + label);
    }

    /** Kleines Testmodell nur fuer den Aggregations-Check. */
    static final class Product {
        int id; String category; BigDecimal price;
    }

    /** Stub-FSql: zeichnet das generierte SQL auf und liefert vorbereitete Antworten. */
    static final class StubSql implements FSql {
        List<String> capturedSql = new ArrayList<String>();
        Object nextQueryOneResult;
        List<?> nextQueryListResult;

        @Override public <T> List<T> queryList(String sql, FParams binder, FRowMapper<T> mapper) {
            capturedSql.add(sql);
            @SuppressWarnings("unchecked")
            List<T> r = (List<T>) nextQueryListResult;
            return r != null ? r : new ArrayList<T>();
        }

        @Override public <T> T queryOne(String sql, FParams binder, FRowMapper<T> mapper) {
            capturedSql.add(sql);
            @SuppressWarnings("unchecked")
            T r = (T) nextQueryOneResult;
            return r;
        }

        @Override public int update(String sql, FParams binder) { capturedSql.add(sql); return 0; }
        @Override public int[] batch(String sql, List<FParams> rows) { capturedSql.add(sql); return new int[0]; }
        @Override public Object updateAndReturnKey(String sql, FParams binder, String keyColumn) {
            capturedSql.add(sql); return null;
        }
    }

    static final class ProductRepository extends FOracleRepository<Product, Integer> {
        ProductRepository(FSql exec) {
            super(exec, "PRODUCTS",
                  FColumn.generatedPk("PRODUCT_ID"),
                  FColumn.of("CATEGORY"),
                  FColumn.of("PRICE"));
        }
        @Override protected Product mapRow(ResultSet rs) { return new Product(); }
        @Override protected Object value(Product p, String col) {
            switch (col) {
                case "CATEGORY": return p.category;
                case "PRICE":    return p.price;
                default: throw new IllegalArgumentException(col);
            }
        }
    }

    public static void main(String[] args) throws Exception {

        // ---------- count(whereClause, binder) ----------
        StubSql stub1 = new StubSql();
        stub1.nextQueryOneResult = 42L;
        ProductRepository repo1 = new ProductRepository(stub1);
        long n = repo1.count("WHERE CATEGORY = ?", ps -> ps.setString(1, "A"));
        assertTrue(n == 42L, "count(where): liefert gestubbten Wert (war: " + n + ")");
        assertTrue(stub1.capturedSql.get(0).equals("SELECT COUNT(*) FROM PRODUCTS WHERE CATEGORY = ?"),
                "count(where): korrektes SQL generiert (war: " + stub1.capturedSql.get(0) + ")");

        // ---------- aggregate() ohne Filter ----------
        StubSql stub2 = new StubSql();
        stub2.nextQueryOneResult = new BigDecimal("19.99");
        ProductRepository repo2 = new ProductRepository(stub2);
        BigDecimal avgAll = repo2.aggregate(FAggregation.AVG, "PRICE");
        assertTrue(avgAll.equals(new BigDecimal("19.99")), "aggregate(AVG) ohne Filter: korrekter Wert");
        assertTrue(stub2.capturedSql.get(0).equals("SELECT AVG(PRICE) FROM PRODUCTS"),
                "aggregate(AVG) ohne Filter: korrektes SQL (war: " + stub2.capturedSql.get(0) + ")");

        // ---------- aggregate() mit Filter ----------
        StubSql stub3 = new StubSql();
        stub3.nextQueryOneResult = new BigDecimal("500.00");
        ProductRepository repo3 = new ProductRepository(stub3);
        BigDecimal sumFiltered = repo3.aggregate(FAggregation.SUM, "PRICE", "WHERE CATEGORY = ?",
                ps -> ps.setString(1, "A"));
        assertTrue(sumFiltered.equals(new BigDecimal("500.00")), "aggregate(SUM) mit Filter: korrekter Wert");
        assertTrue(stub3.capturedSql.get(0).equals("SELECT SUM(PRICE) FROM PRODUCTS WHERE CATEGORY = ?"),
                "aggregate(SUM) mit Filter: korrektes SQL (war: " + stub3.capturedSql.get(0) + ")");

        // ---------- aggregate() lehnt leere Spalte ab ----------
        boolean threw = false;
        try { repo3.aggregate(FAggregation.MIN, ""); } catch (IllegalArgumentException e) { threw = true; }
        assertTrue(threw, "aggregate(): leere column wirft IllegalArgumentException");

        // ---------- groupBy() ohne aggColumn (COUNT(*) je Gruppe) ----------
        StubSql stub4 = new StubSql();
        List<FAbstractRepository.FAggregationRow> stubbedRows = new ArrayList<FAbstractRepository.FAggregationRow>();
        stubbedRows.add(new FAbstractRepository.FAggregationRow("A", new BigDecimal("3")));
        stubbedRows.add(new FAbstractRepository.FAggregationRow("B", new BigDecimal("5")));
        stub4.nextQueryListResult = stubbedRows;
        ProductRepository repo4 = new ProductRepository(stub4);
        List<FAbstractRepository.FAggregationRow> rows = repo4.groupBy("CATEGORY", FAggregation.COUNT, null);
        assertTrue(rows.size() == 2, "groupBy(COUNT,*): 2 Gruppen zurueckgegeben");
        assertTrue(rows.get(0).getGroupValue().equals("A") && rows.get(0).getAggregateValue().intValue() == 3,
                "groupBy(COUNT,*): erste Gruppe korrekt");
        assertTrue(stub4.capturedSql.get(0).equals("SELECT CATEGORY, COUNT(*) FROM PRODUCTS GROUP BY CATEGORY"),
                "groupBy(COUNT,*): korrektes SQL (war: " + stub4.capturedSql.get(0) + ")");

        // ---------- groupBy() mit aggColumn + Filter ----------
        StubSql stub5 = new StubSql();
        stub5.nextQueryListResult = new ArrayList<FAbstractRepository.FAggregationRow>();
        ProductRepository repo5 = new ProductRepository(stub5);
        repo5.groupBy("CATEGORY", FAggregation.AVG, "PRICE", "WHERE PRICE > ?", ps -> ps.setDouble(1, 10.0));
        assertTrue(stub5.capturedSql.get(0).equals(
                "SELECT CATEGORY, AVG(PRICE) FROM PRODUCTS WHERE PRICE > ? GROUP BY CATEGORY"),
                "groupBy(AVG, filter): korrektes SQL (war: " + stub5.capturedSql.get(0) + ")");

        // ---------- groupBy() lehnt fehlende groupColumn ab ----------
        boolean threw2 = false;
        try { repo5.groupBy("", FAggregation.COUNT, null); } catch (IllegalArgumentException e) { threw2 = true; }
        assertTrue(threw2, "groupBy(): leere groupColumn wirft IllegalArgumentException");

        System.out.println("ALLE CHECKS BESTANDEN (" + checks + " von " + checks + ")");
    }
}
