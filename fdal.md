# FDAL — F-Database-Access-Layer (`com.dan.fdal`)

Schlanke, abhängigkeitsfreie DAL für Java 8 / JDBC (getestet gegen Oracle 21c).
Kein Hibernate, kein HikariCP — nur der JDBC-Treiber des Wirt-Projekts wird zur Laufzeit gebraucht.
Alle geprüften `SQLException`s werden in die ungeprüfte `FDataAccessException` gekapselt.

## Architektur

```
FDbConfig (Builder)
    └─> FDatabaseManager (implements FSql, AutoCloseable)
            ├─ FConnectionPool (borrow/release, Validierung)
            └─ inTransaction(FUnitOfWork) ──> FSession (implements FSql)

FRepository<T,ID>  (Interface, CRUD-Vertrag)
    └─ FAbstractRepository<T,ID>  (SQL-Generierung aus FColumn-Metadaten)
            └─ FOracleRepository<T,ID>  (Dialekt fest = ORACLE)
```

**Kernprinzip:** Repositories hängen nur an `FSql` und funktionieren dadurch
identisch innerhalb (`FSession`) wie außerhalb (`FDatabaseManager`) einer Transaktion.

---

## FSql (Interface) — zentrale SQL-Ausführung

```java
<T> List<T> queryList(String sql, FParams binder, FRowMapper<T> mapper);
<T> T       queryOne (String sql, FParams binder, FRowMapper<T> mapper); // erste Zeile oder null
int         update   (String sql, FParams binder);                       // INSERT/UPDATE/DELETE
int[]       batch    (String sql, List<FParams> rows);                   // addBatch()/executeBatch()
Object      updateAndReturnKey(String sql, FParams binder, String keyColumn);
            // INSERT mit RETURN_GENERATED_KEYS; liefert Trigger-/Sequence-Wert
            // (Oracle: meist BigDecimal oder Long → instanceof Number + .intValue())
```

## FParams (@FunctionalInterface) — Parameter-Binder

```java
FParams NONE = ps -> { };                    // leerer Binder
void bind(PreparedStatement ps) throws SQLException;   // Index 1-basiert
```
Beispiel: `ps -> ps.setString(1, "revenue")`. Werte nie in SQL einbauen → keine Injection.

## FRowMapper<T> (@FunctionalInterface)

```java
T map(ResultSet rs) throws SQLException;
```
Mappt die **aktuelle** Zeile; kein eigenes `rs.next()` im Mapper (Cursor steuert der Aufrufer).

## FUnitOfWork (@FunctionalInterface)

```java
void run(FSession session) throws Exception;
```
Wird an `FDatabaseManager.inTransaction(...)` übergeben. Normaler Durchlauf = Commit,
Exception = Rollback + Propagation.

---

## FDbConfig — unveränderliche Konfiguration (Builder)

```java
FDbConfig cfg = FDbConfig.builder()
        .url("jdbc:oracle:thin:@//host:1521/PDBORCL")   // Pflicht
        .user("aldi")
        .password("secret")
        .driverClass("oracle.jdbc.OracleDriver")        // optional (JDBC-4-SPI lädt sonst)
        .dialect(FSqlDialect.ORACLE)                    // Default: ORACLE
        .poolSize(8)                                    // Default: 8, min 1
        .borrowTimeoutMs(5000L)                         // Default: 5000
        .validationTimeoutSec(2)                        // Default: 2
        .build();
```

Getter: `getUrl()`, `getUser()`, `getPassword()`, `getDriverClass()`, `getDialect()`,
`getPoolSize()`, `getBorrowTimeoutMs()`, `getValidationTimeoutSec()`.

## FSqlDialect (Enum)

| Konstante | Batch-Insert | Paging |
|---|---|---|
| `ORACLE`  | `INSERT ALL … SELECT * FROM DUAL` | `OFFSET ? ROWS FETCH NEXT ? ROWS ONLY` |
| `GENERIC` | JDBC `addBatch()/executeBatch()` | `LIMIT ? OFFSET ?` |

---

## FDatabaseManager — Einstiegspunkt (implements FSql, AutoCloseable)

```java
FDatabaseManager db = new FDatabaseManager(cfg);
List<Row> rows = new MyRepository(db).findAll();      // Auto-Commit, Pool-Verbindung je Aufruf
db.inTransaction(session -> {                          // atomar
    MyRepository repo = new MyRepository(session);
    repo.insert(a);
    repo.insert(b);
});
db.close();                                            // Pool schließen
```

Weitere API:
- `static FDatabaseManager initShared(FDbConfig)` / `static FDatabaseManager shared()` — optionale prozessweite Instanz
- `FSqlDialect getDialect()`, `FConnectionPool getPool()`

## FSession — transaktionsgebundene Ausführung (implements FSql)

Wird nur von `inTransaction` erzeugt und an die `FUnitOfWork` gereicht.
Alle Operationen laufen auf **einer** Verbindung; Commit/Rollback steuert der Manager.
- `Connection connection()` — für dialektspezifische Sonderfälle.

## FConnectionPool (AutoCloseable)

Intern von `FDatabaseManager` genutzt; rohe `Connection`s werden nie herausgegeben.
- `Connection borrow()` — validiert (`isValid`), blockiert bis `borrowTimeoutMs`
- `void release(Connection)` — rollt offene Transaktionen zurück, stellt Auto-Commit her
- `int size()`, `int idleCount()`, `void close()`

## FDataAccessException (extends RuntimeException)

Konstruktoren: `(String message)`, `(String message, Throwable cause)` — Original-`SQLException` als cause.

---

## FColumn — Spalten-Metadaten für SQL-Generierung

```java
FColumn.of("METRIC")           // normale Datenspalte
FColumn.pk("ID")               // PK, vom Aufrufer befüllt
FColumn.generatedPk("ID")      // PK von Sequenz/Trigger/IDENTITY → aus INSERTs ausgeschlossen
```
Getter: `getName()`, `isPrimaryKey()`, `isGenerated()`.

## FRepository<T, ID> (Interface)

```java
List<T> findAll();
T       findById(ID id);          // null wenn nicht gefunden
int     insert(T entity);
int     update(T entity);         // per PK
int     deleteById(ID id);
int     insertAll(List<T> list);  // dialektabhängiger Batch
long    count();
```

## FAbstractRepository<T, ID> — Basis mit SQL-Generierung

**Unterklassen implementieren nur:**

```java
protected abstract T mapRow(ResultSet rs) throws SQLException;     // Zeile → Entität
protected abstract Object value(T entity, String column);          // Entität → Spaltenwert
```

**Konstruktor:** `(FSql exec, FSqlDialect dialect, String table, FColumn... columns)`

**Zusätzliche API (über FRepository hinaus):**
- `List<T> findPage(long offset, int limit)` — dialektabhängiges Paging
- `Object insertAndReturnKey(T entity)` — INSERT + generierter Schlüssel (roher JDBC-Wert!)
- `protected List<T> query(String whereClause, FParams binder)` — z. B. `query("WHERE STATUS = ?", ps -> ...)`
- `protected T queryFirst(String whereClause, FParams binder)`
- `protected int insertChunkSize = 100` — Zeilen je `INSERT ALL` (Oracle)
- `protected static Object normalize(Object v)` — `java.util.Date`/`LocalDate`/`LocalDateTime` → `java.sql`-Typen (automatisch bei allen Binds)

**Geschützte Felder:** `sql`, `dialect`, `table`, `columns`, `pk`.

## FOracleRepository<T, ID> — Oracle-Kurzform

```java
public final class ProductRepository extends FOracleRepository<Product, Integer> {
    public ProductRepository(FSql exec) {
        super(exec, "PRODUCTS",
              FColumn.generatedPk("PRODUCT_ID"),
              FColumn.of("PRODUCT_NAME"),
              FColumn.of("CATEGORY_ID"),
              FColumn.of("CURRENT_PRICE"));
    }
    @Override protected Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setProductId(rs.getInt("PRODUCT_ID"));
        p.setProductName(rs.getString("PRODUCT_NAME"));
        // ...
        return p;
    }
    @Override protected Object value(Product p, String col) {
        switch (col) {
            case "PRODUCT_ID":   return p.getProductId();
            case "PRODUCT_NAME": return p.getProductName();
            // ...
            default: throw new IllegalArgumentException(col);
        }
    }
}
```

---

## Typische Patterns

**Schlüssel nach INSERT (Trigger/Sequence):**
```java
Object key = repo.insertAndReturnKey(entity);
if (key instanceof Number) entity.setId(((Number) key).intValue());
```

**Eigene Query im Repository:**
```java
public List<Product> findByCategory(int catId) {
    return query("WHERE CATEGORY_ID = ? ORDER BY PRODUCT_NAME",
                 ps -> ps.setInt(1, catId));
}
```

**Aggregat ohne Entität:**
```java
Long n = sql.queryOne("SELECT COUNT(*) FROM PRODUCTS", FParams.NONE, rs -> rs.getLong(1));
```

**Stub für Headless-Tests:**
```java
class StubSql implements FSql {
    public <T> List<T> queryList(String s, FParams b, FRowMapper<T> m) { return new ArrayList<>(); }
    public <T> T queryOne(String s, FParams b, FRowMapper<T> m) { return null; }
    public int update(String s, FParams b) { return 0; }
    public int[] batch(String s, List<FParams> r) { return new int[0]; }
    public Object updateAndReturnKey(String s, FParams b, String k) { return 1; }
}
```
