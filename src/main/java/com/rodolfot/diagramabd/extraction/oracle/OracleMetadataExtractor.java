package com.rodolfot.diagramabd.extraction.oracle;

import com.rodolfot.diagramabd.domain.schema.ColumnDefinition;
import com.rodolfot.diagramabd.domain.schema.ConstraintDefinition;
import com.rodolfot.diagramabd.domain.schema.ConstraintType;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.domain.schema.ForeignKeyDefinition;
import com.rodolfot.diagramabd.domain.schema.IndexDefinition;
import com.rodolfot.diagramabd.domain.schema.SchemaDefinition;
import com.rodolfot.diagramabd.domain.schema.SequenceDefinition;
import com.rodolfot.diagramabd.domain.schema.TableDefinition;
import com.rodolfot.diagramabd.domain.schema.ViewDefinition;
import com.rodolfot.diagramabd.extraction.MetadataExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Extrai a estrutura completa de um schema Oracle em poucas queries em lote
 * (nao ha N+1 por tabela) e monta o modelo de dominio imutavel.
 * Nao contem regra de negocio: apenas leitura e mapeamento.
 */
@Component
public class OracleMetadataExtractor implements MetadataExtractor {

    private static final Logger log = LoggerFactory.getLogger(OracleMetadataExtractor.class);

    private final NamedParameterJdbcTemplate jdbc;

    public OracleMetadataExtractor(@Qualifier("oracleNamedJdbcTemplate") NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public DatabaseSchemaSnapshot extract(String schemaName, String label) {
        String owner = schemaName == null ? null : schemaName.trim().toUpperCase();
        log.info("Iniciando extracao de metadados do schema '{}'", owner);
        MapSqlParameterSource params = new MapSqlParameterSource("owner", owner);

        Map<String, String> tableComments = loadTableComments(params);
        Map<String, Map<String, String>> columnComments = loadColumnComments(params);
        Map<String, List<ColumnDefinition>> columnsByTable = loadColumns(params, columnComments);
        ConstraintData constraints = loadConstraints(params);
        Map<String, List<IndexDefinition>> indexesByTable = loadIndexes(params);

        List<TableDefinition> tables = new ArrayList<>();
        for (String tableName : loadTableNames(params)) {
            tables.add(assembleTable(tableName, tableComments, columnsByTable, constraints, indexesByTable));
        }

        SchemaDefinition schema = SchemaDefinition.builder()
                .name(owner)
                .tables(tables)
                .views(loadViews(params))
                .sequences(loadSequences(params))
                .build();

        DatabaseSchemaSnapshot snapshot = DatabaseSchemaSnapshot.builder()
                .id(UUID.randomUUID().toString())
                .schemaName(owner)
                .label(label)
                .createdAt(Instant.now())
                .databaseVersion(readDatabaseVersion())
                .generatedBy("diagramabd")
                .schema(schema)
                .build();

        log.info("Extracao concluida: schema '{}' -> {} tabelas, {} views, {} sequences",
                owner, tables.size(), schema.getViews().size(), schema.getSequences().size());
        return snapshot;
    }

    // ------------------------------------------------------------------ tabelas

    private List<String> loadTableNames(MapSqlParameterSource params) {
        return jdbc.queryForList(OracleMetadataQueries.TABLES, params, String.class);
    }

    private Map<String, String> loadTableComments(MapSqlParameterSource params) {
        Map<String, String> map = new LinkedHashMap<>();
        jdbc.query(OracleMetadataQueries.TABLE_COMMENTS, params, rs ->
                map.put(rs.getString("table_name"), rs.getString("comments")));
        return map;
    }

    // ------------------------------------------------------------------ colunas

    private Map<String, Map<String, String>> loadColumnComments(MapSqlParameterSource params) {
        Map<String, Map<String, String>> map = new LinkedHashMap<>();
        jdbc.query(OracleMetadataQueries.COLUMN_COMMENTS, params, rs -> {
            String comment = rs.getString("comments");
            if (comment != null) {
                map.computeIfAbsent(rs.getString("table_name"), k -> new LinkedHashMap<>())
                        .put(rs.getString("column_name"), comment);
            }
        });
        return map;
    }

    private Map<String, List<ColumnDefinition>> loadColumns(MapSqlParameterSource params,
                                                            Map<String, Map<String, String>> columnComments) {
        Map<String, List<ColumnDefinition>> map = new LinkedHashMap<>();
        jdbc.query(OracleMetadataQueries.COLUMNS, params, rs -> {
            String table = rs.getString("table_name");
            String column = rs.getString("column_name");
            String comment = columnComments.getOrDefault(table, Map.of()).get(column);
            // DATA_DEFAULT e coluna LONG; getString cobre defaults tipicos. Valores
            // muito grandes podem retornar truncados/nulos -> tratado como best-effort.
            String defaultValue = safeString(() -> rs.getString("data_default"));

            ColumnDefinition col = ColumnDefinition.builder()
                    .name(column)
                    .position(rs.getInt("column_id"))
                    .dataType(rs.getString("data_type"))
                    .length(nullableInt(rs.getObject("char_length")))
                    .precision(nullableInt(rs.getObject("data_precision")))
                    .scale(nullableInt(rs.getObject("data_scale")))
                    .nullable("Y".equalsIgnoreCase(rs.getString("nullable")))
                    .defaultValue(trimToNull(defaultValue))
                    .comment(comment)
                    .build();
            map.computeIfAbsent(table, k -> new ArrayList<>()).add(col);
        });
        return map;
    }

    // -------------------------------------------------------------- constraints

    private ConstraintData loadConstraints(MapSqlParameterSource params) {
        Map<String, RawConstraint> byName = new LinkedHashMap<>();
        jdbc.query(OracleMetadataQueries.CONSTRAINTS, params, rs -> {
            RawConstraint c = new RawConstraint();
            c.name = rs.getString("constraint_name");
            c.table = rs.getString("table_name");
            c.type = ConstraintType.fromOracleCode(rs.getString("constraint_type"));
            c.searchCondition = safeString(() -> rs.getString("search_condition"));
            c.referencedConstraint = rs.getString("r_constraint_name");
            c.deleteRule = rs.getString("delete_rule");
            byName.put(c.name, c);
        });

        Map<String, List<String>> columnsByConstraint = new LinkedHashMap<>();
        jdbc.query(OracleMetadataQueries.CONSTRAINT_COLUMNS, params, rs ->
                columnsByConstraint.computeIfAbsent(rs.getString("constraint_name"), k -> new ArrayList<>())
                        .add(rs.getString("column_name")));

        return new ConstraintData(byName, columnsByConstraint);
    }

    // ------------------------------------------------------------------ indices

    private Map<String, List<IndexDefinition>> loadIndexes(MapSqlParameterSource params) {
        Map<String, RawIndex> byName = new LinkedHashMap<>();
        jdbc.query(OracleMetadataQueries.INDEXES, params, rs -> {
            RawIndex i = new RawIndex();
            i.name = rs.getString("index_name");
            i.table = rs.getString("table_name");
            i.unique = "UNIQUE".equalsIgnoreCase(rs.getString("uniqueness"));
            i.type = rs.getString("index_type");
            byName.put(i.name, i);
        });
        jdbc.query(OracleMetadataQueries.INDEX_COLUMNS, params, rs -> {
            RawIndex i = byName.get(rs.getString("index_name"));
            if (i != null) {
                i.columns.add(rs.getString("column_name"));
            }
        });

        Map<String, List<IndexDefinition>> byTable = new LinkedHashMap<>();
        for (RawIndex i : byName.values()) {
            IndexDefinition idx = IndexDefinition.builder()
                    .name(i.name)
                    .unique(i.unique)
                    .indexType(i.type)
                    .columns(i.columns)
                    .build();
            byTable.computeIfAbsent(i.table, k -> new ArrayList<>()).add(idx);
        }
        return byTable;
    }

    // -------------------------------------------------------------------- views

    private List<ViewDefinition> loadViews(MapSqlParameterSource params) {
        List<ViewDefinition> views = new ArrayList<>();
        jdbc.query(OracleMetadataQueries.VIEWS, params, rs -> views.add(ViewDefinition.builder()
                .name(rs.getString("view_name"))
                .text(safeString(() -> rs.getString("view_text")))
                .build()));
        return views;
    }

    // ---------------------------------------------------------------- sequences

    private List<SequenceDefinition> loadSequences(MapSqlParameterSource params) {
        List<SequenceDefinition> sequences = new ArrayList<>();
        jdbc.query(OracleMetadataQueries.SEQUENCES, params, rs -> sequences.add(SequenceDefinition.builder()
                .name(rs.getString("sequence_name"))
                .minValue(bigInt(rs.getBigDecimal("min_value")))
                .maxValue(bigInt(rs.getBigDecimal("max_value")))
                .incrementBy(bigInt(rs.getBigDecimal("increment_by")))
                .cacheSize(nullableLong(rs.getObject("cache_size")))
                .cycle("Y".equalsIgnoreCase(rs.getString("cycle_flag")))
                .lastNumber(bigInt(rs.getBigDecimal("last_number")))
                .build()));
        return sequences;
    }

    // -------------------------------------------------------------- montagem

    private TableDefinition assembleTable(String tableName,
                                          Map<String, String> tableComments,
                                          Map<String, List<ColumnDefinition>> columnsByTable,
                                          ConstraintData constraints,
                                          Map<String, List<IndexDefinition>> indexesByTable) {
        List<ColumnDefinition> columns = columnsByTable.getOrDefault(tableName, List.of()).stream()
                .sorted(Comparator.comparingInt(ColumnDefinition::getPosition))
                .toList();

        ConstraintDefinition pk = null;
        List<ForeignKeyDefinition> fks = new ArrayList<>();
        List<ConstraintDefinition> uniques = new ArrayList<>();
        List<ConstraintDefinition> checks = new ArrayList<>();

        for (RawConstraint c : constraints.byName().values()) {
            if (!tableName.equals(c.table) || c.type == null) {
                continue;
            }
            List<String> cols = constraints.columnsByConstraint().getOrDefault(c.name, List.of());
            switch (c.type) {
                case PRIMARY_KEY -> pk = ConstraintDefinition.builder()
                        .name(c.name).type(ConstraintType.PRIMARY_KEY).columns(cols).build();
                case UNIQUE -> uniques.add(ConstraintDefinition.builder()
                        .name(c.name).type(ConstraintType.UNIQUE).columns(cols).build());
                case CHECK -> checks.add(ConstraintDefinition.builder()
                        .name(c.name).type(ConstraintType.CHECK).columns(cols)
                        .searchCondition(c.searchCondition).build());
                case FOREIGN_KEY -> fks.add(buildForeignKey(c, cols, constraints));
            }
        }

        return TableDefinition.builder()
                .name(tableName)
                .comment(tableComments.get(tableName))
                .columns(columns)
                .primaryKey(pk)
                .foreignKeys(fks)
                .uniqueConstraints(uniques)
                .checkConstraints(checks)
                .indexes(indexesByTable.getOrDefault(tableName, List.of()))
                .build();
    }

    private ForeignKeyDefinition buildForeignKey(RawConstraint fk, List<String> cols, ConstraintData constraints) {
        RawConstraint referenced = constraints.byName().get(fk.referencedConstraint);
        String refTable = referenced != null ? referenced.table : null;
        List<String> refCols = referenced != null
                ? constraints.columnsByConstraint().getOrDefault(referenced.name, List.of())
                : List.of();
        return ForeignKeyDefinition.builder()
                .name(fk.name)
                .columns(cols)
                .referencedTable(refTable)
                .referencedColumns(refCols)
                .deleteRule(fk.deleteRule)
                .build();
    }

    // -------------------------------------------------------------- utilitarios

    private String readDatabaseVersion() {
        try {
            return jdbc.getJdbcTemplate().execute(
                    (ConnectionCallback<String>) conn -> conn.getMetaData().getDatabaseProductVersion());
        } catch (Exception e) {
            log.warn("Nao foi possivel ler a versao do banco: {}", e.getMessage());
            return "unknown";
        }
    }

    private interface StringSupplier {
        String get() throws Exception;
    }

    private static String safeString(StringSupplier supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer nullableInt(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }

    private static Long nullableLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static BigInteger bigInt(java.math.BigDecimal value) {
        return value == null ? null : value.toBigInteger();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    // ---- holders de linhas cruas (nao expostos fora da extracao) ----

    private static final class RawConstraint {
        String name;
        String table;
        ConstraintType type;
        String searchCondition;
        String referencedConstraint;
        String deleteRule;
    }

    private static final class RawIndex {
        String name;
        String table;
        boolean unique;
        String type;
        final List<String> columns = new ArrayList<>();
    }

    private record ConstraintData(Map<String, RawConstraint> byName,
                                  Map<String, List<String>> columnsByConstraint) {
    }
}
