package com.rodolfot.diagramabd.extraction.oracle;

/**
 * SQL do Data Dictionary Oracle, centralizado. Todas as queries usam a familia
 * ALL_* (compativel com acesso nao-DBA) e recebem o owner via bind {@code :owner}.
 *
 * Notas de compatibilidade:
 *  - SEARCH_CONDITION_VC (VARCHAR2) existe a partir do 12.2; evita a coluna LONG
 *    SEARCH_CONDITION. Caso o alvo seja mais antigo, ver fallback no extractor.
 *  - ALL_VIEWS.TEXT_VC (VARCHAR2 4000) evita a coluna LONG TEXT.
 */
public final class OracleMetadataQueries {

    private OracleMetadataQueries() {
    }

    public static final String TABLES = """
            SELECT table_name
              FROM all_tables
             WHERE owner = :owner
             ORDER BY table_name
            """;

    public static final String TABLE_COMMENTS = """
            SELECT table_name, comments
              FROM all_tab_comments
             WHERE owner = :owner
               AND table_type = 'TABLE'
            """;

    public static final String COLUMNS = """
            SELECT table_name,
                   column_name,
                   data_type,
                   data_length,
                   char_length,
                   data_precision,
                   data_scale,
                   nullable,
                   data_default,
                   column_id
              FROM all_tab_columns
             WHERE owner = :owner
             ORDER BY table_name, column_id
            """;

    public static final String COLUMN_COMMENTS = """
            SELECT table_name, column_name, comments
              FROM all_col_comments
             WHERE owner = :owner
            """;

    public static final String CONSTRAINTS = """
            SELECT constraint_name,
                   table_name,
                   constraint_type,
                   search_condition_vc AS search_condition,
                   r_owner,
                   r_constraint_name,
                   delete_rule,
                   status
              FROM all_constraints
             WHERE owner = :owner
               AND constraint_type IN ('P','U','C','R')
            """;

    public static final String CONSTRAINT_COLUMNS = """
            SELECT constraint_name,
                   table_name,
                   column_name,
                   position
              FROM all_cons_columns
             WHERE owner = :owner
             ORDER BY constraint_name, position
            """;

    public static final String INDEXES = """
            SELECT index_name,
                   table_name,
                   uniqueness,
                   index_type
              FROM all_indexes
             WHERE table_owner = :owner
             ORDER BY index_name
            """;

    public static final String INDEX_COLUMNS = """
            SELECT index_name,
                   table_name,
                   column_name,
                   column_position
              FROM all_ind_columns
             WHERE table_owner = :owner
             ORDER BY index_name, column_position
            """;

    public static final String VIEWS = """
            SELECT view_name, text_vc AS view_text
              FROM all_views
             WHERE owner = :owner
             ORDER BY view_name
            """;

    public static final String SEQUENCES = """
            SELECT sequence_name,
                   min_value,
                   max_value,
                   increment_by,
                   cache_size,
                   cycle_flag,
                   last_number
              FROM all_sequences
             WHERE sequence_owner = :owner
             ORDER BY sequence_name
            """;
}
