package com.rodolfot.diagramabd.diagram;

import com.rodolfot.diagramabd.domain.schema.ColumnDefinition;
import com.rodolfot.diagramabd.domain.schema.ForeignKeyDefinition;
import com.rodolfot.diagramabd.domain.schema.TableDefinition;
import org.springframework.stereotype.Component;

/**
 * Gera um erDiagram Mermaid. No modo detalhado lista colunas com tipo e marcador
 * PK/FK; no resumido mostra apenas as tabelas e suas ligacoes.
 */
@Component
public class MermaidDiagramGenerator implements DiagramGenerator {

    @Override
    public DiagramFormat format() {
        return DiagramFormat.MERMAID;
    }

    @Override
    public String generate(com.rodolfot.diagramabd.domain.schema.SchemaDefinition schema, DiagramOptions options) {
        StringBuilder sb = new StringBuilder("erDiagram\n");

        for (TableDefinition table : schema.getTables()) {
            if (!options.accepts(table.getName())) {
                continue;
            }
            sb.append("  ").append(sanitize(table.getName()));
            if (options.detailed()) {
                sb.append(" {\n");
                for (ColumnDefinition col : table.getColumns()) {
                    String key = table.isPrimaryKeyColumn(col.getName()) ? "PK"
                            : table.isForeignKeyColumn(col.getName()) ? "FK" : "";
                    sb.append("    ")
                            .append(mermaidType(col.renderType())).append(' ')
                            .append(sanitize(col.getName()));
                    if (!key.isEmpty()) {
                        sb.append(' ').append(key);
                    }
                    if (!col.isNullable()) {
                        sb.append(" \"required\"");
                    }
                    sb.append('\n');
                }
                sb.append("  }\n");
            } else {
                sb.append('\n');
            }
        }

        for (TableDefinition table : schema.getTables()) {
            if (!options.accepts(table.getName())) {
                continue;
            }
            for (ForeignKeyDefinition fk : table.getForeignKeys()) {
                if (fk.getReferencedTable() == null || !options.accepts(fk.getReferencedTable())) {
                    continue;
                }
                sb.append("  ")
                        .append(sanitize(fk.getReferencedTable()))
                        .append(" ||--o{ ")
                        .append(sanitize(table.getName()))
                        .append(" : ")
                        .append(sanitize(fk.getName()))
                        .append('\n');
            }
        }
        return sb.toString();
    }

    /** Mermaid nao aceita parenteses no tipo; troca por underscores. */
    private String mermaidType(String type) {
        return type.replace('(', '_').replace(')', ' ').replace(',', '_').trim();
    }

    private String sanitize(String name) {
        return name == null ? "UNKNOWN" : name.replaceAll("[^A-Za-z0-9_]", "_");
    }
}
