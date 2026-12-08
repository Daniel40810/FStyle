package com.dan.fdal;

import com.dan.fdal.FAggregation;
import com.dan.fdal.FColumn;
import com.dan.fdal.FOracleRepository;
import com.dan.fdal.testing.MockFSql;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class MockFSqlSmokeTest {

    static int checks = 0;
    static void assertTrue(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FEHLGESCHLAGEN: " + label);
        System.out.println("OK: " + label);
    }

    static final class Product {
        int id; String name; BigDecimal price;
        Product() { }
        Product(int id, String name, BigDecimal price) { this.id = id; this.name = name; this.price = price; }
    }

    static final class ProductRepository extends FOracleRepository<Product, Integer> {
        ProductRepository(MockFSql exec) {
            super(exec, "PRODUCTS",
                  FColumn.generatedPk("PRODUCT_ID"),
                  FColumn.of("PRODUCT_NAME"),
                  FColumn.of("PRICE"));
        }
        @Override protected Product mapRow(ResultSet rs) { return new Product(); } // ungenutzt, Ergebnisse werden gestubbt
        @Override protected Object value(Product p, String col) {
            switch (col) {
                case "PRODUCT_ID":    return p.id;
                case "PRODUCT_NAME": return p.name;
                case "PRICE":        return p.price;
                default: throw new IllegalArgumentException(col);
            }
        }
    }

    public static void main(String[] args) throws Exception {

        // ---------- 1) Unstubbed: neutrale Defaults, keine Exception ----------
        MockFSql freshMock = new MockFSql();
        ProductRepository freshRepo = new ProductRepository(freshMock);
        List<Product> emptyResult = freshRepo.findAll();
        assertTrue(emptyResult != null && emptyResult.isEmpty(), "Ungestubbt: findAll() liefert leere Liste statt null/Exception");
        Product missing = freshRepo.findById(999);
        assertTrue(missing == null, "Ungestubbt: findById() liefert null statt Exception");
        long zeroCount = freshRepo.count();
        assertTrue(zeroCount == 0L, "Ungestubbt: count() liefert 0");

        // ---------- 2) findById: SQL + gebundener Parameter geprueft ----------
        MockFSql mock = new MockFSql();
        Product stubbedProduct = new Product(7, "Widget", new BigDecimal("9.99"));
        mock.stubQueryOne("FROM PRODUCTS WHERE PRODUCT_ID", stubbedProduct);

        ProductRepository repo = new ProductRepository(mock);
        Product found = repo.findById(7);
        assertTrue(found == stubbedProduct, "findById: liefert gestubbtes Objekt");
        assertTrue(mock.callCount() == 1, "findById: genau 1 Aufruf aufgezeichnet");
        assertTrue(mock.lastCall().sql.contains("PRODUCT_ID = ?"), "findById: SQL enthaelt WHERE-Bedingung");
        assertTrue(mock.lastCall().params.get(1).equals(7), "findById: Parameter 1 == 7 (echt gebunden, nicht nur SQL-Text)");

        // ---------- 3) insertAndReturnKey: generierter Schluessel ----------
        mock.stubGeneratedKey("INSERT INTO PRODUCTS", 42);
        Object key = repo.insertAndReturnKey(new Product(0, "Neu", new BigDecimal("5.00")));
        assertTrue(key.equals(42), "insertAndReturnKey: liefert gestubbten Schluessel");
        MockFSql.Call insertCall = mock.lastCall();
        assertTrue(insertCall.sql.startsWith("INSERT INTO PRODUCTS"), "insertAndReturnKey: korrektes SQL");
        assertTrue(insertCall.params.get(1).equals("Neu"), "insertAndReturnKey: PRODUCT_NAME korrekt gebunden");
        assertTrue(insertCall.params.get(2).equals(new BigDecimal("5.00")), "insertAndReturnKey: PRICE korrekt gebunden");

        // ---------- 4) update(): Zeilenanzahl ----------
        mock.stubUpdateCount("UPDATE PRODUCTS", 1);
        Product toUpdate = new Product(7, "Widget Pro", new BigDecimal("12.99"));
        int updated = repo.update(toUpdate);
        assertTrue(updated == 1, "update: liefert gestubbte Zeilenanzahl");

        // ---------- 5) deleteById(): Parameter-Erfassung ----------
        mock.stubUpdateCount("DELETE FROM PRODUCTS", 1);
        repo.deleteById(7);
        assertTrue(mock.lastCall().sql.startsWith("DELETE FROM PRODUCTS"), "deleteById: korrektes SQL");
        assertTrue(mock.lastCall().params.get(1).equals(7), "deleteById: PK-Parameter korrekt gebunden");

        // ---------- 6) Neue Aggregations-API funktioniert genauso ueber MockFSql ----------
        mock.stubQueryOne("AVG(PRICE) FROM PRODUCTS", new BigDecimal("14.49"));
        BigDecimal avg = repo.aggregate(FAggregation.AVG, "PRICE");
        assertTrue(avg.equals(new BigDecimal("14.49")), "aggregate() ueber MockFSql liefert gestubbten Wert");

        // ---------- 7) findAll(): Liste mehrerer Objekte ----------
        List<Product> stubbedList = new ArrayList<Product>();
        stubbedList.add(new Product(1, "A", BigDecimal.ONE));
        stubbedList.add(new Product(2, "B", BigDecimal.TEN));
        mock.stubQueryList("SELECT * FROM PRODUCTS", stubbedList);
        List<Product> all = repo.findAll();
        assertTrue(all.size() == 2, "findAll: liefert gestubbte 2-elementige Liste");

        // ---------- 8) resetCalls(): Aufzeichnung leeren, Stubs bleiben ----------
        int before = mock.callCount();
        assertTrue(before > 0, "Vor resetCalls: Aufrufe vorhanden");
        mock.resetCalls();
        assertTrue(mock.callCount() == 0, "resetCalls: Aufzeichnung geleert");
        Product stillStubbed = repo.findById(7);
        assertTrue(stillStubbed == stubbedProduct, "resetCalls: Stubs bleiben nach Reset erhalten");

        System.out.println("ALLE CHECKS BESTANDEN (" + checks + " von " + checks + ")");
    }
}
