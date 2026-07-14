package com.rodolfot.diagramabd.diagram;

import com.rodolfot.diagramabd.domain.schema.ColumnDefinition;
import com.rodolfot.diagramabd.domain.schema.ForeignKeyDefinition;
import com.rodolfot.diagramabd.domain.schema.SchemaDefinition;
import com.rodolfot.diagramabd.domain.schema.TableDefinition;
import org.springframework.stereotype.Component;

/**
 * Gera Graphviz DOT com tabelas em nos "record" (HTML-like). Renderizavel por
 * `dot -Tsvg`. PK em negrito, FK em italico, obrigatorio marcado com '*'.
 */
@Component
public class GraphvizDotGenerator implements DiagramGenerator {

    @Override
    public DiagramFormat format() {
        return DiagramFormat.DOT;
    }

    @Override
    public String generate(SchemaDefinition schema, DiagramOptions options) {
        StringBuilder sb = new StringBuilder();
        sb.append("digraph ").append(sanitize(schema.getName())).append(" {\n");
        sb.append("  rankdir=LR;\n");
        sb.append("  node [shape=plaintext, fontname=\"Helvetica\"];\n");

        for (TableDefinition table : schema.getTables()) {
            if (!options.accepts(table.getName())) {
                continue;
            }
            sb.append("  ").append(sanitize(table.getName())).append(" [label=<\n");
            sb.append("    <table border=\"1\" cellborder=\"0\" cellspacing=\"0\">\n");
            sb.append("      <tr><td bgcolor=\"#4a5568\"><font color=\"white\"><b>")
                    .append(escape(table.getName())).append("</b></font></td></tr>\n");
            if (options.detailed()) {
                for (ColumnDefinition col : table.getColumns()) {
                    sb.append("      <tr><td align=\"left\">").append(renderColumn(table, col)).append("</td></tr>\n");
                }
            }
            sb.append("    </table>>];\n");
        }

        for (TableDefinition table : schema.getTables()) {
            if (!options.accepts(table.getName())) {
                continue;
            }
            for (ForeignKeyDefinition fk : table.getForeignKeys()) {
                if (fk.getReferencedTable() == null || !options.accepts(fk.getReferencedTable())) {
                    continue;
                }
                sb.append("  ").append(sanitize(table.getName()))
                        .append(" -> ").append(sanitize(fk.getReferencedTable()))
                        .append(" [label=\"").append(escape(fk.getName())).append("\"];\n");
            }
        }
        sb.append("}\n");
        return sb.toString();
    }

    private String renderColumn(TableDefinition table, ColumnDefinition col) {
        String name = escape(col.getName());
        if (table.isPrimaryKeyColumn(col.getName())) {
            name = "<b>" + name + "</b>";
        } else if (table.isForeignKeyColumn(col.getName())) {
            name = "<i>" + name + "</i>";
        }
        String required = col.isNullable() ? "" : "*";
        return "%s%s : %s".formatted(name, required, escape(col.renderType()));
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String sanitize(String name) {
        return name == null ? "UNKNOWN" : name.replaceAll("[^A-Za-z0-9_]", "_");
    }
}
