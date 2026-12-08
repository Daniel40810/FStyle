package com.dan.fdal.text;

import com.dan.fdal.FDataAccessException;
import com.dan.fdal.FParams;
import com.dan.fdal.FSql;

import java.util.List;

/**
 * DDL-Lifecycle-Hilfen für Oracle-CTXSYS-Volltextindizes.
 *
 * <p>Erzeugt/löscht NICHT automatisch Indizes im Hintergrund - liefert
 * ausführungsbereite DDL/PL-SQL-Skripte als String zur Review, die der
 * Aufrufer bewusst per SQL-Tool oder {@code FSql.update(...)} ausführt.
 * Lese-Operationen (Listing, Existenzprüfung) und die Sync-Operation laufen
 * direkt über {@link FSql}.</p>
 *
 * <p>Jeder Index bekommt eine eigene Lexer-Preference (Konvention:
 * {@code <INDEX_NAME>_LEXER>}, siehe {@link FTextIndexConfig#getLexerPreferenceName()}),
 * damit die Sprache (Stemming) pro Index unabhängig konfigurierbar ist.</p>
 */
public final class FTextIndexManager {

    /**
     * Name der schemaweiten PL/SQL-Funktion, die {@code CTX_DOC.MARKUP} kapselt
     * (siehe {@link #generateHighlightFunctionDdl()} und
     * {@link FTextSearchEngine#searchWithHighlight}). Einmalig pro Schema
     * anzulegen, nicht pro Index.
     */
    public static final String HIGHLIGHT_FUNCTION_NAME = "FTEXT_HIGHLIGHT";

    private FTextIndexManager() { }

    /**
     * Erzeugt einen PL/SQL-Block (Lexer-Preference) gefolgt vom
     * {@code CREATE INDEX ... INDEXTYPE IS CTXSYS.CONTEXT}-Statement.
     * Reiner Text zum Review/Ausführen im SQL-Tool - kein automatischer Aufruf.
     */
    public static String generateCreateIndexDdl(FTextIndexConfig cfg) {
        String lexer = cfg.getLexerPreferenceName();
        StringBuilder sb = new StringBuilder();
        sb.append("-- Lexer-Preference fuer sprachspezifisches Stemming (").append(cfg.getLanguage()).append(")\n");
        sb.append("BEGIN\n");
        sb.append("  CTX_DDL.CREATE_PREFERENCE('").append(lexer).append("', 'BASIC_LEXER');\n");
        sb.append("  CTX_DDL.SET_ATTRIBUTE('").append(lexer).append("', 'INDEX_STEMS', '")
          .append(cfg.getLanguage()).append("');\n");
        if (cfg.isCaseSensitive()) {
            sb.append("  CTX_DDL.SET_ATTRIBUTE('").append(lexer).append("', 'MIXED_CASE', 'YES');\n");
        }
        sb.append("END;\n/\n\n");

        sb.append("-- CONTEXT-Index auf ").append(cfg.getTableName()).append(".").append(cfg.getColumnName()).append("\n");
        sb.append("CREATE INDEX ").append(cfg.getIndexName())
          .append(" ON ").append(cfg.getTableName())
          .append("(").append(cfg.getColumnName()).append(")\n");
        sb.append("  INDEXTYPE IS CTXSYS.CONTEXT\n");
        sb.append("  PARAMETERS ('LEXER ").append(lexer).append("');\n");
        return sb.toString();
    }

    /** DDL zum vollständigen Entfernen: Index zuerst, danach die Lexer-Preference. */
    public static String generateDropIndexDdl(FTextIndexConfig cfg) {
        StringBuilder sb = new StringBuilder();
        sb.append("DROP INDEX ").append(cfg.getIndexName()).append(";\n\n");
        sb.append("BEGIN\n");
        sb.append("  CTX_DDL.DROP_PREFERENCE('").append(cfg.getLexerPreferenceName()).append("');\n");
        sb.append("EXCEPTION WHEN OTHERS THEN NULL; -- Preference evtl. bereits entfernt\n");
        sb.append("END;\n/\n");
        return sb.toString();
    }

    /**
     * DDL fuer die schemaweite Highlight-Hilfsfunktion (einmalig pro Schema,
     * NICHT pro Index - benoetigt fuer {@link FTextSearchEngine#searchWithHighlight}).
     *
     * <p>Kapselt {@code CTX_DOC.MARKUP} in einer reinen VARCHAR2-Funktion, weil
     * dessen {@code plaintext IN BOOLEAN}-Parameter sich nicht direkt per JDBC
     * binden laesst (bekannte Einschraenkung von PL/SQL-BOOLEAN ueber
     * CallableStatement). Die Funktion ist dadurch aus einem gewoehnlichen
     * SELECT heraus aufrufbar - kein CallableStatement/OUT-Parameter auf der
     * Java-Seite noetig.</p>
     *
     * <p>Nutzt bewusst ASCII-Steuerzeichen (SOH/STX,
     * {@link FTextHighlight#START_MARKER}/{@link FTextHighlight#END_MARKER})
     * statt HTML-Tags als Markup, damit Quelltext mit {@code < > &} nicht das
     * Rendering in der aufrufenden UI zerstoert.</p>
     */
    public static String generateHighlightFunctionDdl() {
        String start = "CHR(1)"; // entspricht FTextHighlight.START_MARKER ("\u0001")
        String end = "CHR(2)";   // entspricht FTextHighlight.END_MARKER ("\u0002")
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE OR REPLACE FUNCTION ").append(HIGHLIGHT_FUNCTION_NAME).append("(\n");
        sb.append("    p_index_name  IN VARCHAR2,\n");
        sb.append("    p_textkey     IN VARCHAR2,\n");
        sb.append("    p_text_query  IN VARCHAR2\n");
        sb.append(") RETURN VARCHAR2\n");
        sb.append("IS\n");
        sb.append("    v_result VARCHAR2(4000);\n");
        sb.append("BEGIN\n");
        sb.append("    CTX_DOC.MARKUP(\n");
        sb.append("        index_name => p_index_name,\n");
        sb.append("        textkey    => p_textkey,\n");
        sb.append("        text_query => p_text_query,\n");
        sb.append("        restab     => v_result,\n");
        sb.append("        starttag   => ").append(start).append(",\n");
        sb.append("        endtag     => ").append(end).append(",\n");
        sb.append("        plaintext  => TRUE\n");
        sb.append("    );\n");
        sb.append("    RETURN v_result;\n");
        sb.append("EXCEPTION\n");
        sb.append("    WHEN OTHERS THEN\n");
        sb.append("        RETURN NULL; -- z.B. textkey nicht (mehr) im Index vorhanden\n");
        sb.append("END ").append(HIGHLIGHT_FUNCTION_NAME).append(";\n/\n");
        return sb.toString();
    }

    /**
     * Listet alle CTXSYS-CONTEXT-Indizes im aktuellen Schema
     * ({@code USER_INDEXES}/{@code USER_IND_COLUMNS} - kein DBA-Privileg noetig).
     * {@code primaryKeyColumn} und {@code language} sind in der Rückgabe nicht
     * bekannt und stehen auf den Defaults ("ID" / "ENGLISH") - bei Bedarf per
     * {@code FTextIndexConfig.builder()...build()} selbst nachtragen.
     */
    public static List<FTextIndexConfig> listExistingIndices(FSql exec) {
        requireNonNull(exec, "exec");
        String sql = "SELECT ui.index_name AS index_name, ui.table_name AS table_name, "
                + "uic.column_name AS column_name "
                + "FROM user_indexes ui "
                + "JOIN user_ind_columns uic "
                + "  ON uic.index_name = ui.index_name AND uic.table_name = ui.table_name "
                + "WHERE ui.ityp_name = 'CONTEXT' "
                + "ORDER BY ui.table_name, ui.index_name";
        try {
            return exec.queryList(sql, FParams.NONE, rs -> FTextIndexConfig.builder()
                    .indexName(rs.getString("index_name"))
                    .table(rs.getString("table_name"))
                    .column(rs.getString("column_name"))
                    .build());
        } catch (FDataAccessException e) {
            throw new FTextSearchException("Index-Liste konnte nicht gelesen werden: " + e.getMessage(), e);
        }
    }

    /** True, wenn ein CONTEXT-Index mit diesem Namen im aktuellen Schema existiert. */
    public static boolean indexExists(FSql exec, String indexName) {
        requireNonNull(exec, "exec");
        String sql = "SELECT COUNT(*) AS c FROM user_indexes "
                + "WHERE index_name = ? AND ityp_name = 'CONTEXT'";
        try {
            Long count = exec.queryOne(sql, ps -> ps.setString(1, indexName), rs -> rs.getLong("c"));
            return count != null && count > 0;
        } catch (FDataAccessException e) {
            throw new FTextSearchException("Index-Pruefung fehlgeschlagen: " + e.getMessage(), e);
        }
    }

    /**
     * Synchronisiert den Index nach Masseneinfuegungen/-aenderungen (Oracle Text
     * haelt Aenderungen sonst nur im Pending-Bereich vor und liefert veraltete
     * Treffer). Nutzt intern {@code FSql.update(...)} mit einem anonymen
     * PL/SQL-Block - der Oracle-Thin-Treiber fuehrt das korrekt aus. Sollte es
     * in Ausnahmefaellen Probleme geben, alternativ ueber
     * {@code FSession.connection().prepareCall(...)} ausfuehren.
     */
    public static void synchronizeIndex(FSql exec, FTextIndexConfig index) {
        requireNonNull(exec, "exec");
        requireNonNull(index, "index");
        try {
            exec.update("BEGIN CTX_DDL.SYNC_INDEX(?); END;",
                    ps -> ps.setString(1, index.getIndexName()));
        } catch (FDataAccessException e) {
            throw new FTextSearchException("Sync fehlgeschlagen fuer "
                    + index.getIndexName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Loescht nur den Index selbst (nicht die Lexer-Preference - fuer
     * vollstaendige Bereinigung {@link #generateDropIndexDdl(FTextIndexConfig)}
     * verwenden bzw. manuell ausfuehren).
     */
    public static void dropIndex(FSql exec, FTextIndexConfig index) {
        requireNonNull(exec, "exec");
        requireNonNull(index, "index");
        try {
            exec.update("DROP INDEX " + index.getIndexName(), FParams.NONE);
        } catch (FDataAccessException e) {
            throw new FTextSearchException("DROP INDEX fehlgeschlagen fuer "
                    + index.getIndexName() + ": " + e.getMessage(), e);
        }
    }

    private static void requireNonNull(Object o, String name) {
        if (o == null) {
            throw new IllegalArgumentException(name + " darf nicht null sein");
        }
    }
}
