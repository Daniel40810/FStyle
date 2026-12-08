package com.dan.fdal.text;

import com.dan.fdal.FDataAccessException;
import com.dan.fdal.FParams;
import com.dan.fdal.FRowMapper;
import com.dan.fdal.FSql;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Allgemeingültige Oracle-CTXSYS-Volltextsuche auf Basis von FDAL.
 *
 * <p>Arbeitet ausschließlich über {@link FSql} (also gleichermaßen mit
 * {@code FDatabaseManager} außerhalb wie mit {@code FSession} innerhalb einer
 * Transaktion) und kennt keine konkrete Entität - jede Tabelle/Spalte, die per
 * {@link FTextIndexConfig} beschrieben ist, kann durchsucht werden.</p>
 *
 * <p><b>Bewusst KEINE Dialekt-Abstraktion</b> (anders als
 * {@code FAbstractRepository}/{@code FOracleRepository}): CTXSYS ist eine
 * Oracle-Exklusivfunktion, ein GENERIC-Äquivalent gibt es nicht und würde hier
 * nur unnötige Komplexität erzeugen.</p>
 *
 * <pre>
 * FTextIndexConfig idx = FTextIndexConfig.builder()
 *         .indexName("CTX_COLOR_DESC").table("CA_COLOR")
 *         .column("DESCRIPTION").primaryKeyColumn("COLOR_ID")
 *         .build();
 *
 * List&lt;FTextSearchResult&lt;ColorDTO&gt;&gt; hits = FTextSearchEngine.search(
 *         db, idx, FTextSearchQuery.term("warm reddish"),
 *         rs -&gt; ColorDTO.fromResultSet(rs, "tags"));
 *
 * hits.forEach(h -&gt; System.out.println(h.getEntity() + " [" + h.getScore() + "%]"));
 * </pre>
 */
public final class FTextSearchEngine {

    private FTextSearchEngine() { }

    // -----------------------------------------------------------------
    // Suche
    // -----------------------------------------------------------------

    /**
     * Volltextsuche mit Relevanz-Ranking. Erzeugt intern:
     * <pre>
     * SELECT t.*, SCORE(1) AS CTX_SCORE
     * FROM &lt;table&gt; t
     * WHERE CONTAINS(t.&lt;column&gt;, ?, 1) &gt; 0
     * ORDER BY CTX_SCORE DESC
     * </pre>
     *
     * @param exec   FDatabaseManager oder FSession
     * @param index  beschreibt Tabelle/Spalte/PK
     * @param query  CTXSYS-Ausdruck, sicher über {@link FTextSearchQuery} gebaut
     * @param mapper mappt die Entität aus der aktuellen Zeile - OHNE die Score-Spalte,
     *               die liest die Engine selbst per Spaltenname ("CTX_SCORE")
     */
    public static <T> List<FTextSearchResult<T>> search(
            FSql exec,
            FTextIndexConfig index,
            FTextSearchQuery query,
            FRowMapper<T> mapper
    ) {
        return searchWhere(exec, index, query, null, FParams.NONE, mapper);
    }

    /**
     * Wie {@link #search}, mit zusätzlicher WHERE-Erweiterung (z. B. Statusfilter).
     *
     * <p><b>Wichtig:</b> {@code additionalWhere} darf KEIN eigenes "WHERE" enthalten,
     * nur die Fortsetzung (z. B. {@code "AND t.STATUS = ?"}). {@code extraBinder}
     * muss seine Parameter ab Bind-Index 2 setzen - Index 1 ist bereits durch die
     * CTXSYS-Query belegt.</p>
     *
     * <pre>
     * searchWhere(db, idx, FTextSearchQuery.term("warm"),
     *         "AND t.STATUS = ?",
     *         ps -&gt; ps.setString(2, "ACTIVE"),
     *         mapper);
     * </pre>
     */
    public static <T> List<FTextSearchResult<T>> searchWhere(
            FSql exec,
            FTextIndexConfig index,
            FTextSearchQuery query,
            String additionalWhere,
            FParams extraBinder,
            FRowMapper<T> mapper
    ) {
        requireNonNull(exec, "exec");
        requireNonNull(index, "index");
        requireNonNull(query, "query");
        requireNonNull(mapper, "mapper");
        FParams binder = extraBinder == null ? FParams.NONE : extraBinder;

        String sql = buildSearchSql(index, additionalWhere);
        FRowMapper<FTextSearchResult<T>> composite = rs -> mapResultRow(rs, mapper);

        try {
            return exec.queryList(sql,
                    ps -> {
                        ps.setString(1, query.getExpression());
                        binder.bind(ps);
                    },
                    composite);
        } catch (FDataAccessException e) {
            throw new FTextSearchException("Volltextsuche fehlgeschlagen auf "
                    + index.getIndexName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Wie {@link #search}, liefert zusätzlich einen CTXSYS-markierten Volltext
     * der indexierten Spalte in der Zeile - lesbar per {@link FTextHighlight#parse}
     * oder direkt als Ausschnitt via {@link FTextHighlight#excerpt}.
     *
     * <p><b>Voraussetzung:</b> Die PL/SQL-Funktion
     * {@value FTextIndexManager#HIGHLIGHT_FUNCTION_NAME} muss einmalig im Schema
     * angelegt sein - DDL dafür liefert
     * {@link FTextIndexManager#generateHighlightFunctionDdl()}. Ist die Funktion
     * nicht vorhanden, wirft diese Methode eine {@link FTextSearchException}
     * (ORA-00904 - ungueltiger Bezeichner).</p>
     *
     * <p>Erzeugt intern:</p>
     * <pre>
     * SELECT t.*, SCORE(1) AS CTX_SCORE,
     *        FTEXT_HIGHLIGHT(?, TO_CHAR(t.&lt;pk&gt;), ?) AS CTX_HIGHLIGHT
     * FROM &lt;table&gt; t
     * WHERE CONTAINS(t.&lt;column&gt;, ?, 1) &gt; 0
     * ORDER BY CTX_SCORE DESC
     * </pre>
     *
     * <p>Die im Mapper gelesene Rohspalte {@code CTX_HIGHLIGHT} enthaelt den
     * KOMPLETTEN markierten Dokumenttext (nicht nur einen Ausschnitt) - fuer
     * eine Kurzvorschau {@link FTextHighlight#excerpt} nachschalten.</p>
     */
    public static <T> List<FTextSearchResult<T>> searchWithHighlight(
            FSql exec,
            FTextIndexConfig index,
            FTextSearchQuery query,
            FRowMapper<T> mapper
    ) {
        requireNonNull(exec, "exec");
        requireNonNull(index, "index");
        requireNonNull(query, "query");
        requireNonNull(mapper, "mapper");

        String sql = buildHighlightSearchSql(index);
        FRowMapper<FTextSearchResult<T>> composite = rs -> mapResultRow(rs, mapper);

        try {
            return exec.queryList(sql,
                    ps -> {
                        ps.setString(1, index.getIndexName());
                        ps.setString(2, query.getExpression());
                        ps.setString(3, query.getExpression());
                    },
                    composite);
        } catch (FDataAccessException e) {
            throw new FTextSearchException("Highlight-Suche fehlgeschlagen auf "
                    + index.getIndexName() + " (ist " + FTextIndexManager.HIGHLIGHT_FUNCTION_NAME
                    + " im Schema angelegt? siehe FTextIndexManager.generateHighlightFunctionDdl()): "
                    + e.getMessage(), e);
        }
    }

    /**
     * Score einer einzelnen bekannten Zeile (per Primärschlüssel), ohne die
     * Entität selbst zu laden. Liefert 0, wenn die Zeile nicht (mehr) matcht.
     */
    public static int score(
            FSql exec,
            FTextIndexConfig index,
            FTextSearchQuery query,
            Object primaryKeyValue
    ) {
        requireNonNull(exec, "exec");
        requireNonNull(index, "index");
        requireNonNull(query, "query");
        String sql = "SELECT SCORE(1) AS CTX_SCORE FROM " + index.getTableName()
                + " t WHERE CONTAINS(t." + index.getColumnName() + ", ?, 1) > 0"
                + " AND t." + index.getPrimaryKeyColumn() + " = ?";
        try {
            Integer result = exec.queryOne(sql,
                    ps -> {
                        ps.setString(1, query.getExpression());
                        ps.setObject(2, primaryKeyValue);
                    },
                    rs -> rs.getInt("CTX_SCORE"));
            return result == null ? 0 : result;
        } catch (FDataAccessException e) {
            throw new FTextSearchException("Score-Abfrage fehlgeschlagen auf "
                    + index.getIndexName() + ": " + e.getMessage(), e);
        }
    }

    /** Trefferanzahl einer Query, ohne die Zeilen selbst zu laden. */
    public static long hitCount(FSql exec, FTextIndexConfig index, FTextSearchQuery query) {
        requireNonNull(exec, "exec");
        requireNonNull(index, "index");
        requireNonNull(query, "query");
        String sql = "SELECT COUNT(*) AS HIT_COUNT FROM " + index.getTableName()
                + " t WHERE CONTAINS(t." + index.getColumnName() + ", ?, 1) > 0";
        try {
            Long result = exec.queryOne(sql,
                    ps -> ps.setString(1, query.getExpression()),
                    rs -> rs.getLong("HIT_COUNT"));
            return result == null ? 0L : result;
        } catch (FDataAccessException e) {
            throw new FTextSearchException("Hit-Count fehlgeschlagen auf "
                    + index.getIndexName() + ": " + e.getMessage(), e);
        }
    }

    // -----------------------------------------------------------------
    // Intern
    // -----------------------------------------------------------------

    private static <T> FTextSearchResult<T> mapResultRow(ResultSet rs, FRowMapper<T> mapper)
            throws SQLException {
        int score = rs.getInt("CTX_SCORE");
        T entity = mapper.map(rs);
        return new FTextSearchResult<>(entity, score);
    }

    private static String buildSearchSql(FTextIndexConfig index, String additionalWhere) {
        StringBuilder sb = new StringBuilder(160);
        sb.append("SELECT t.*, SCORE(1) AS CTX_SCORE FROM ")
          .append(index.getTableName())
          .append(" t WHERE CONTAINS(t.")
          .append(index.getColumnName())
          .append(", ?, 1) > 0");
        if (additionalWhere != null && !additionalWhere.trim().isEmpty()) {
            sb.append(' ').append(additionalWhere.trim());
        }
        sb.append(" ORDER BY CTX_SCORE DESC");
        return sb.toString();
    }

    private static String buildHighlightSearchSql(FTextIndexConfig index) {
        return "SELECT t.*, SCORE(1) AS CTX_SCORE, "
                + FTextIndexManager.HIGHLIGHT_FUNCTION_NAME + "(?, TO_CHAR(t."
                + index.getPrimaryKeyColumn() + "), ?) AS CTX_HIGHLIGHT "
                + "FROM " + index.getTableName() + " t "
                + "WHERE CONTAINS(t." + index.getColumnName() + ", ?, 1) > 0 "
                + "ORDER BY CTX_SCORE DESC";
    }

    private static void requireNonNull(Object o, String name) {
        if (o == null) {
            throw new IllegalArgumentException(name + " darf nicht null sein");
        }
    }
}
