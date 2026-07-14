package com.rodolfot.diagramabd;

import com.rodolfot.diagramabd.diagram.DiagramOptions;
import com.rodolfot.diagramabd.diagram.MermaidDiagramGenerator;
import com.rodolfot.diagramabd.diff.SchemaComparator;
import com.rodolfot.diagramabd.domain.diff.ChangeType;
import com.rodolfot.diagramabd.domain.diff.SchemaDiff;
import com.rodolfot.diagramabd.domain.diff.TableDiff;
import com.rodolfot.diagramabd.domain.schema.ColumnDefinition;
import com.rodolfot.diagramabd.domain.schema.ConstraintDefinition;
import com.rodolfot.diagramabd.domain.schema.ConstraintType;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.domain.schema.ForeignKeyDefinition;
import com.rodolfot.diagramabd.domain.schema.SchemaDefinition;
import com.rodolfot.diagramabd.domain.schema.TableDefinition;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exemplo funcional end-to-end SEM Oracle: monta duas "fotos" do schema em
 * momentos distintos, compara e gera o diagrama. Serve tambem de teste do
 * motor de diff e do gerador Mermaid.
 */
class SchemaDiffAndDiagramTest {

    private final SchemaComparator comparator = new SchemaComparator();

    @Test
    void detectaTabelaColunaEFkAdicionadasOuAlteradas() {
        DatabaseSchemaSnapshot before = snapshot("v1", schemaV1());
        DatabaseSchemaSnapshot after = snapshot("v2", schemaV2());

        SchemaDiff diff = comparator.compare(before, after);

        // CLIENTE: coluna EMAIL adicionada
        TableDiff cliente = tableDiff(diff, "CLIENTE");
        assertThat(cliente.getChangeType()).isEqualTo(ChangeType.MODIFIED);
        assertThat(cliente.getColumnDiffs())
                .anySatisfy(c -> {
                    assertThat(c.getColumnName()).isEqualTo("EMAIL");
                    assertThat(c.getChangeType()).isEqualTo(ChangeType.ADDED);
                });

        // CONTA: SALDO mudou de NUMBER(15,2) nullable para NUMBER(18,2) NOT NULL
        TableDiff conta = tableDiff(diff, "CONTA");
        assertThat(conta.getColumnDiffs())
                .anySatisfy(c -> {
                    assertThat(c.getColumnName()).isEqualTo("SALDO");
                    assertThat(c.getChangeType()).isEqualTo(ChangeType.MODIFIED);
                    assertThat(c.getChanges()).extracting("field")
                            .contains("precision", "nullable");
                });

        // Tabela nova
        assertThat(diff.getTableDiffs())
                .anySatisfy(t -> {
                    assertThat(t.getTableName()).isEqualTo("MOVIMENTO");
                    assertThat(t.getChangeType()).isEqualTo(ChangeType.ADDED);
                });

        assertThat(diff.getSummary().getTablesAdded()).isEqualTo(1);
        assertThat(diff.getSummary().getColumnsAdded()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void geraDiagramaMermaidComPkFkETipos() {
        String mermaid = new MermaidDiagramGenerator()
                .generate(schemaV2(), DiagramOptions.defaults());

        assertThat(mermaid).startsWith("erDiagram");
        assertThat(mermaid).contains("CLIENTE");
        assertThat(mermaid).contains("CONTA");
        assertThat(mermaid).contains("PK");
        assertThat(mermaid).contains("||--o{"); // relacionamento CLIENTE 1--N CONTA
    }

    // ---------------------------------------------------------- fixtures

    private DatabaseSchemaSnapshot snapshot(String id, SchemaDefinition schema) {
        return DatabaseSchemaSnapshot.builder()
                .id(id).schemaName(schema.getName()).createdAt(Instant.now())
                .databaseVersion("Oracle 19c").generatedBy("test").schema(schema).build();
    }

    private SchemaDefinition schemaV1() {
        TableDefinition cliente = TableDefinition.builder()
                .name("CLIENTE")
                .column(col("ID", "NUMBER", 19, 0, false, 1))
                .column(col("NOME", "VARCHAR2", null, null, false, 2))
                .primaryKey(pk("PK_CLIENTE", "ID"))
                .build();

        TableDefinition conta = TableDefinition.builder()
                .name("CONTA")
                .column(col("ID", "NUMBER", 19, 0, false, 1))
                .column(col("CLIENTE_ID", "NUMBER", 19, 0, false, 2))
                .column(numeric("SALDO", 15, 2, true, 3))
                .primaryKey(pk("PK_CONTA", "ID"))
                .foreignKey(fk("FK_CONTA_CLIENTE", "CLIENTE_ID", "CLIENTE", "ID"))
                .build();

        return SchemaDefinition.builder().name("BANCOTST_SCH").table(cliente).table(conta).build();
    }

    private SchemaDefinition schemaV2() {
        TableDefinition cliente = TableDefinition.builder()
                .name("CLIENTE")
                .column(col("ID", "NUMBER", 19, 0, false, 1))
                .column(col("NOME", "VARCHAR2", null, null, false, 2))
                .column(col("EMAIL", "VARCHAR2", null, null, true, 3)) // nova coluna
                .primaryKey(pk("PK_CLIENTE", "ID"))
                .build();

        TableDefinition conta = TableDefinition.builder()
                .name("CONTA")
                .column(col("ID", "NUMBER", 19, 0, false, 1))
                .column(col("CLIENTE_ID", "NUMBER", 19, 0, false, 2))
                .column(numeric("SALDO", 18, 2, false, 3)) // precisao e nullability alteradas
                .primaryKey(pk("PK_CONTA", "ID"))
                .foreignKey(fk("FK_CONTA_CLIENTE", "CLIENTE_ID", "CLIENTE", "ID"))
                .build();

        TableDefinition movimento = TableDefinition.builder() // tabela nova
                .name("MOVIMENTO")
                .column(col("ID", "NUMBER", 19, 0, false, 1))
                .column(col("CONTA_ID", "NUMBER", 19, 0, false, 2))
                .primaryKey(pk("PK_MOVIMENTO", "ID"))
                .foreignKey(fk("FK_MOV_CONTA", "CONTA_ID", "CONTA", "ID"))
                .build();

        return SchemaDefinition.builder().name("BANCOTST_SCH")
                .table(cliente).table(conta).table(movimento).build();
    }

    private ColumnDefinition col(String name, String type, Integer prec, Integer scale, boolean nullable, int pos) {
        return ColumnDefinition.builder().name(name).dataType(type)
                .precision(prec).scale(scale).nullable(nullable).position(pos).build();
    }

    private ColumnDefinition numeric(String name, int prec, int scale, boolean nullable, int pos) {
        return col(name, "NUMBER", prec, scale, nullable, pos);
    }

    private ConstraintDefinition pk(String name, String... cols) {
        return ConstraintDefinition.builder().name(name).type(ConstraintType.PRIMARY_KEY)
                .columns(java.util.List.of(cols)).build();
    }

    private ForeignKeyDefinition fk(String name, String col, String refTable, String refCol) {
        return ForeignKeyDefinition.builder().name(name).column(col)
                .referencedTable(refTable).referencedColumn(refCol).build();
    }

    private TableDiff tableDiff(SchemaDiff diff, String table) {
        return diff.getTableDiffs().stream()
                .filter(t -> t.getTableName().equals(table)).findFirst().orElseThrow();
    }
}
