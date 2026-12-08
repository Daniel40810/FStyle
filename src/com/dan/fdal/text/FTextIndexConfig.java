package com.dan.fdal.text;

/**
 * Beschreibt einen bestehenden (oder geplanten) Oracle-CTXSYS-Volltextindex:
 * Tabelle, indexierte Spalte, Primärschlüssel-Spalte, Sprache.
 *
 * Rein deskriptiv - eine {@code FTextIndexConfig}-Instanz erzeugt oder verändert
 * für sich genommen keine Datenbankobjekte. Für DDL-Erzeugung siehe
 * {@link FTextIndexManager#generateCreateIndexDdl(FTextIndexConfig)}.
 *
 * Unveränderlich (immutable), Konstruktion ausschließlich über {@link #builder()}.
 *
 * <pre>
 * FTextIndexConfig cfg = FTextIndexConfig.builder()
 *         .indexName("CTX_COLOR_DESC")
 *         .table("CA_COLOR")
 *         .column("DESCRIPTION")
 *         .primaryKeyColumn("COLOR_ID")
 *         .language("GERMAN")
 *         .build();
 * </pre>
 */
public final class FTextIndexConfig {

    private final String indexName;
    private final String tableName;
    private final String columnName;
    private final String primaryKeyColumn;
    private final String language;
    private final boolean caseSensitive;

    private FTextIndexConfig(Builder b) {
        this.indexName = b.indexName;
        this.tableName = b.tableName;
        this.columnName = b.columnName;
        this.primaryKeyColumn = b.primaryKeyColumn;
        this.language = b.language;
        this.caseSensitive = b.caseSensitive;
    }

    public String getIndexName() { return indexName; }
    public String getTableName() { return tableName; }
    public String getColumnName() { return columnName; }
    public String getPrimaryKeyColumn() { return primaryKeyColumn; }
    public String getLanguage() { return language; }
    public boolean isCaseSensitive() { return caseSensitive; }

    /**
     * Name der zugehörigen Lexer-Preference (Konvention: {@code <INDEX_NAME>_LEXER}).
     * Wird von {@link FTextIndexManager} beim DDL-Erzeugen/-Löschen verwendet.
     */
    public String getLexerPreferenceName() {
        return indexName + "_LEXER";
    }

    @Override
    public String toString() {
        return "FTextIndexConfig{" + indexName + " ON " + tableName + "(" + columnName + ")}";
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String indexName;
        private String tableName;
        private String columnName;
        private String primaryKeyColumn = "ID";
        private String language = "ENGLISH";
        private boolean caseSensitive = false;

        private Builder() { }

        /** Pflicht. Name des CTXSYS-CONTEXT-Index, z. B. "CTX_COLOR_DESC". */
        public Builder indexName(String indexName) {
            this.indexName = indexName;
            return this;
        }

        /** Pflicht. Tabelle, auf der der Index liegt. */
        public Builder table(String tableName) {
            this.tableName = tableName;
            return this;
        }

        /** Pflicht. Indexierte Textspalte. */
        public Builder column(String columnName) {
            this.columnName = columnName;
            return this;
        }

        /** Default "ID". Wird von {@link FTextSearchEngine#score} für die WHERE-Klausel benötigt. */
        public Builder primaryKeyColumn(String primaryKeyColumn) {
            this.primaryKeyColumn = primaryKeyColumn;
            return this;
        }

        /** Default "ENGLISH". Sprache für Stemming der Lexer-Preference (z. B. "GERMAN"). */
        public Builder language(String language) {
            this.language = language;
            return this;
        }

        /** Default false. Setzt MIXED_CASE-Attribut der Lexer-Preference beim DDL-Erzeugen. */
        public Builder caseSensitive(boolean caseSensitive) {
            this.caseSensitive = caseSensitive;
            return this;
        }

        public FTextIndexConfig build() {
            requireText(indexName, "indexName");
            requireText(tableName, "table");
            requireText(columnName, "column");
            requireText(primaryKeyColumn, "primaryKeyColumn");
            requireText(language, "language");
            return new FTextIndexConfig(this);
        }

        private static void requireText(String value, String field) {
            if (value == null || value.trim().isEmpty()) {
                throw new IllegalStateException(field + " ist Pflicht und darf nicht leer sein");
            }
        }
    }
}
