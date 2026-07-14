package com.rodolfot.diagramabd.report;

import com.rodolfot.diagramabd.domain.diff.ChangeType;
import com.rodolfot.diagramabd.domain.diff.ColumnDiff;
import com.rodolfot.diagramabd.domain.diff.FieldChange;
import com.rodolfot.diagramabd.domain.diff.ObjectDiff;
import com.rodolfot.diagramabd.domain.diff.SchemaDiff;
import com.rodolfot.diagramabd.domain.diff.TableDiff;
import org.springframework.stereotype.Service;

/**
 * Renderiza um {@link SchemaDiff} em formatos legiveis (texto e HTML).
 * O formato JSON e obtido serializando o proprio SchemaDiff via Jackson.
 */
@Service
public class DiffReportService {

    public String toText(SchemaDiff diff) {
        StringBuilder sb = new StringBuilder();
        sb.append("DIFF ESTRUTURAL - schema ").append(diff.getSchemaName()).append('\n');
        sb.append("de ").append(diff.getFromSnapshotId()).append(" -> ").append(diff.getToSnapshotId()).append('\n');
        sb.append("gerado em ").append(diff.getGeneratedAt()).append("\n\n");

        var s = diff.getSummary();
        sb.append("RESUMO: ")
                .append(s.getTablesAdded()).append(" tabelas+ / ")
                .append(s.getTablesRemoved()).append(" tabelas- / ")
                .append(s.getTablesModified()).append(" tabelas~ | ")
                .append(s.getColumnsAdded()).append(" colunas+ / ")
                .append(s.getColumnsRemoved()).append(" colunas- / ")
                .append(s.getColumnsModified()).append(" colunas~\n");
        if (s.isEmpty()) {
            sb.append("\nNenhuma mudanca estrutural detectada.\n");
            return sb.toString();
        }
        sb.append('\n');

        for (TableDiff t : diff.getTableDiffs()) {
            sb.append(marker(t.getChangeType())).append(" TABELA ").append(t.getTableName()).append('\n');
            for (FieldChange fc : t.getTableChanges()) {
                sb.append("    * ").append(field(fc)).append('\n');
            }
            for (ColumnDiff c : t.getColumnDiffs()) {
                sb.append("    ").append(marker(c.getChangeType())).append(" coluna ").append(c.getColumnName());
                if (!c.getChanges().isEmpty()) {
                    sb.append(": ");
                    sb.append(String.join("; ", c.getChanges().stream().map(this::field).toList()));
                }
                sb.append('\n');
            }
            appendObjects(sb, "constraint", t.getConstraintDiffs());
            appendObjects(sb, "fk", t.getForeignKeyDiffs());
            appendObjects(sb, "index", t.getIndexDiffs());
            sb.append('\n');
        }
        appendObjectSection(sb, "VIEWS", diff.getViewDiffs());
        appendObjectSection(sb, "SEQUENCES", diff.getSequenceDiffs());
        return sb.toString();
    }

    public String toHtml(SchemaDiff diff) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html><html lang=\"pt-br\"><head><meta charset=\"utf-8\">");
        sb.append("<title>Diff ").append(esc(diff.getSchemaName())).append("</title>");
        sb.append("<style>body{font-family:system-ui,sans-serif;margin:2rem;color:#1a202c}")
                .append("h1{font-size:1.3rem}table{border-collapse:collapse;width:100%;margin:.5rem 0}")
                .append("td,th{border:1px solid #e2e8f0;padding:.35rem .6rem;text-align:left;font-size:.85rem}")
                .append(".ADDED{color:#276749}.REMOVED{color:#c53030}.MODIFIED{color:#b7791f}")
                .append(".tbl{margin-bottom:1.5rem}code{background:#edf2f7;padding:0 .25rem}</style></head><body>");
        sb.append("<h1>Diff estrutural &mdash; ").append(esc(diff.getSchemaName())).append("</h1>");
        var s = diff.getSummary();
        sb.append("<p>").append(s.getTablesAdded()).append(" tabelas adicionadas, ")
                .append(s.getTablesRemoved()).append(" removidas, ")
                .append(s.getTablesModified()).append(" alteradas &mdash; total de ")
                .append(s.totalChanges()).append(" mudancas.</p>");

        for (TableDiff t : diff.getTableDiffs()) {
            sb.append("<div class=\"tbl\"><h2 class=\"").append(t.getChangeType()).append("\">")
                    .append(t.getChangeType()).append(" &middot; ").append(esc(t.getTableName())).append("</h2>");
            if (!t.getColumnDiffs().isEmpty()) {
                sb.append("<table><tr><th>Coluna</th><th>Mudanca</th><th>Detalhe</th></tr>");
                for (ColumnDiff c : t.getColumnDiffs()) {
                    sb.append("<tr><td>").append(esc(c.getColumnName())).append("</td><td class=\"")
                            .append(c.getChangeType()).append("\">").append(c.getChangeType()).append("</td><td>");
                    sb.append(esc(String.join("; ", c.getChanges().stream().map(this::field).toList())));
                    sb.append("</td></tr>");
                }
                sb.append("</table>");
            }
            appendHtmlObjects(sb, t.getConstraintDiffs());
            appendHtmlObjects(sb, t.getForeignKeyDiffs());
            appendHtmlObjects(sb, t.getIndexDiffs());
            sb.append("</div>");
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    // --------------------------------------------------------------- helpers

    private void appendObjects(StringBuilder sb, String label, java.util.List<ObjectDiff> diffs) {
        for (ObjectDiff od : diffs) {
            sb.append("    ").append(marker(od.getChangeType())).append(' ').append(label).append(' ')
                    .append(od.getName());
            if (!od.getChanges().isEmpty()) {
                sb.append(": ").append(String.join("; ", od.getChanges().stream().map(this::field).toList()));
            }
            sb.append('\n');
        }
    }

    private void appendObjectSection(StringBuilder sb, String title, java.util.List<ObjectDiff> diffs) {
        var changed = diffs.stream().filter(d -> d.getChangeType() != ChangeType.UNCHANGED).toList();
        if (changed.isEmpty()) {
            return;
        }
        sb.append(title).append('\n');
        for (ObjectDiff od : changed) {
            sb.append("  ").append(marker(od.getChangeType())).append(' ').append(od.getName()).append('\n');
        }
        sb.append('\n');
    }

    private void appendHtmlObjects(StringBuilder sb, java.util.List<ObjectDiff> diffs) {
        if (diffs.isEmpty()) {
            return;
        }
        sb.append("<table><tr><th>Objeto</th><th>Tipo</th><th>Mudanca</th></tr>");
        for (ObjectDiff od : diffs) {
            sb.append("<tr><td>").append(esc(od.getName())).append("</td><td>").append(esc(od.getKind()))
                    .append("</td><td class=\"").append(od.getChangeType()).append("\">")
                    .append(od.getChangeType()).append("</td></tr>");
        }
        sb.append("</table>");
    }

    private String field(FieldChange fc) {
        return "%s: %s -> %s".formatted(fc.getField(), fc.getOldValue(), fc.getNewValue());
    }

    private String marker(ChangeType type) {
        return switch (type) {
            case ADDED -> "[+]";
            case REMOVED -> "[-]";
            case MODIFIED -> "[~]";
            case UNCHANGED -> "[ ]";
        };
    }

    private String esc(String v) {
        return v == null ? "" : v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
