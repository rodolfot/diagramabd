package com.rodolfot.diagramabd.diff;

import com.rodolfot.diagramabd.domain.diff.ChangeType;
import com.rodolfot.diagramabd.domain.diff.ColumnDiff;
import com.rodolfot.diagramabd.domain.diff.DiffSummary;
import com.rodolfot.diagramabd.domain.diff.FieldChange;
import com.rodolfot.diagramabd.domain.diff.ObjectDiff;
import com.rodolfot.diagramabd.domain.diff.SchemaDiff;
import com.rodolfot.diagramabd.domain.diff.TableDiff;
import com.rodolfot.diagramabd.domain.schema.ColumnDefinition;
import com.rodolfot.diagramabd.domain.schema.ConstraintDefinition;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.domain.schema.ForeignKeyDefinition;
import com.rodolfot.diagramabd.domain.schema.IndexDefinition;
import com.rodolfot.diagramabd.domain.schema.SchemaDefinition;
import com.rodolfot.diagramabd.domain.schema.SequenceDefinition;
import com.rodolfot.diagramabd.domain.schema.TableDefinition;
import com.rodolfot.diagramabd.domain.schema.ViewDefinition;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * Motor de diff estrutural. Compara dois snapshots por identidade logica
 * (nome uppercase de cada objeto) e classifica cada elemento como
 * ADDED / REMOVED / MODIFIED / UNCHANGED. Totalmente puro (sem I/O).
 */
@Component
public class SchemaComparator {

    public SchemaDiff compare(DatabaseSchemaSnapshot from, DatabaseSchemaSnapshot to) {
        SchemaDefinition oldS = from.getSchema();
        SchemaDefinition newS = to.getSchema();

        List<TableDiff> tableDiffs = diffTables(oldS, newS);
        List<ObjectDiff> viewDiffs = diffViews(oldS, newS);
        List<ObjectDiff> sequenceDiffs = diffSequences(oldS, newS);

        return new SchemaDiff(
                to.getSchemaName(),
                from.getId(),
                to.getId(),
                Instant.now(),
                tableDiffs,
                viewDiffs,
                sequenceDiffs,
                summarize(tableDiffs, viewDiffs, sequenceDiffs));
    }

    // ------------------------------------------------------------------ tables

    private List<TableDiff> diffTables(SchemaDefinition oldS, SchemaDefinition newS) {
        Map<String, TableDefinition> oldMap = index(oldS.getTables(), t -> key(t.getName()));
        Map<String, TableDefinition> newMap = index(newS.getTables(), t -> key(t.getName()));

        List<TableDiff> result = new ArrayList<>();
        for (String name : union(oldMap.keySet(), newMap.keySet())) {
            TableDefinition o = oldMap.get(name);
            TableDefinition n = newMap.get(name);

            if (o == null) {
                result.add(new TableDiff(n.getName(), ChangeType.ADDED, List.of(),
                        allColumnsAs(n, ChangeType.ADDED), List.of(), List.of(), List.of()));
            } else if (n == null) {
                result.add(new TableDiff(o.getName(), ChangeType.REMOVED, List.of(),
                        allColumnsAs(o, ChangeType.REMOVED), List.of(), List.of(), List.of()));
            } else {
                TableDiff diff = diffTable(o, n);
                if (diff.hasChanges()) {
                    result.add(diff);
                }
            }
        }
        return result;
    }

    private TableDiff diffTable(TableDefinition o, TableDefinition n) {
        List<FieldChange> tableChanges = new ArrayList<>();
        addChange(tableChanges, "comment", o.getComment(), n.getComment());
        addChange(tableChanges, "primaryKey", pkSignature(o), pkSignature(n));

        List<ColumnDiff> columnDiffs = diffColumns(o, n);
        List<ObjectDiff> constraintDiffs = new ArrayList<>();
        constraintDiffs.addAll(diffConstraints("UNIQUE", o.getUniqueConstraints(), n.getUniqueConstraints()));
        constraintDiffs.addAll(diffConstraints("CHECK", o.getCheckConstraints(), n.getCheckConstraints()));
        List<ObjectDiff> fkDiffs = diffForeignKeys(o.getForeignKeys(), n.getForeignKeys());
        List<ObjectDiff> indexDiffs = diffIndexes(o.getIndexes(), n.getIndexes());

        boolean changed = !tableChanges.isEmpty()
                || columnDiffs.stream().anyMatch(c -> c.getChangeType() != ChangeType.UNCHANGED)
                || !constraintDiffs.isEmpty() || !fkDiffs.isEmpty() || !indexDiffs.isEmpty();

        return new TableDiff(n.getName(),
                changed ? ChangeType.MODIFIED : ChangeType.UNCHANGED,
                tableChanges,
                columnDiffs.stream().filter(c -> c.getChangeType() != ChangeType.UNCHANGED).toList(),
                constraintDiffs, fkDiffs, indexDiffs);
    }

    // ----------------------------------------------------------------- columns

    private List<ColumnDiff> diffColumns(TableDefinition o, TableDefinition n) {
        Map<String, ColumnDefinition> oldMap = index(o.getColumns(), c -> key(c.getName()));
        Map<String, ColumnDefinition> newMap = index(n.getColumns(), c -> key(c.getName()));

        List<ColumnDiff> result = new ArrayList<>();
        for (String name : union(oldMap.keySet(), newMap.keySet())) {
            ColumnDefinition oc = oldMap.get(name);
            ColumnDefinition nc = newMap.get(name);
            if (oc == null) {
                result.add(new ColumnDiff(nc.getName(), ChangeType.ADDED, List.of()));
            } else if (nc == null) {
                result.add(new ColumnDiff(oc.getName(), ChangeType.REMOVED, List.of()));
            } else {
                List<FieldChange> changes = columnFieldChanges(oc, nc);
                result.add(new ColumnDiff(nc.getName(),
                        changes.isEmpty() ? ChangeType.UNCHANGED : ChangeType.MODIFIED, changes));
            }
        }
        return result;
    }

    private List<FieldChange> columnFieldChanges(ColumnDefinition o, ColumnDefinition n) {
        List<FieldChange> changes = new ArrayList<>();
        addChange(changes, "dataType", o.getDataType(), n.getDataType());
        addChange(changes, "length", o.getLength(), n.getLength());
        addChange(changes, "precision", o.getPrecision(), n.getPrecision());
        addChange(changes, "scale", o.getScale(), n.getScale());
        addChange(changes, "nullable", o.isNullable(), n.isNullable());
        addChange(changes, "defaultValue", o.getDefaultValue(), n.getDefaultValue());
        addChange(changes, "comment", o.getComment(), n.getComment());
        return changes;
    }

    private List<ColumnDiff> allColumnsAs(TableDefinition t, ChangeType type) {
        return t.getColumns().stream().map(c -> new ColumnDiff(c.getName(), type, List.of())).toList();
    }

    // ------------------------------------------------- constraints / fks / idx

    private List<ObjectDiff> diffConstraints(String kind, List<ConstraintDefinition> oldList,
                                             List<ConstraintDefinition> newList) {
        return diffNamed(kind, oldList, newList, ConstraintDefinition::getName, this::constraintSignature);
    }

    private List<ObjectDiff> diffForeignKeys(List<ForeignKeyDefinition> oldList,
                                             List<ForeignKeyDefinition> newList) {
        return diffNamed("FK", oldList, newList, ForeignKeyDefinition::getName, ForeignKeyDefinition::signature);
    }

    private List<ObjectDiff> diffIndexes(List<IndexDefinition> oldList, List<IndexDefinition> newList) {
        return diffNamed("INDEX", oldList, newList, IndexDefinition::getName, this::indexSignature);
    }

    /**
     * Diff generico de objetos nomeados: ADDED/REMOVED por presenca, MODIFIED
     * quando a assinatura estrutural muda. UNCHANGED e omitido do resultado.
     */
    private <T> List<ObjectDiff> diffNamed(String kind, List<T> oldList, List<T> newList,
                                           Function<T, String> nameFn, Function<T, String> signatureFn) {
        Map<String, T> oldMap = index(oldList, t -> key(nameFn.apply(t)));
        Map<String, T> newMap = index(newList, t -> key(nameFn.apply(t)));

        List<ObjectDiff> result = new ArrayList<>();
        for (String name : union(oldMap.keySet(), newMap.keySet())) {
            T o = oldMap.get(name);
            T n = newMap.get(name);
            if (o == null) {
                result.add(new ObjectDiff(kind, nameFn.apply(n), ChangeType.ADDED, List.of()));
            } else if (n == null) {
                result.add(new ObjectDiff(kind, nameFn.apply(o), ChangeType.REMOVED, List.of()));
            } else {
                String os = signatureFn.apply(o);
                String ns = signatureFn.apply(n);
                if (!Objects.equals(os, ns)) {
                    result.add(new ObjectDiff(kind, nameFn.apply(n), ChangeType.MODIFIED,
                            List.of(new FieldChange("signature", os, ns))));
                }
            }
        }
        return result;
    }

    // -------------------------------------------------------- views / sequences

    private List<ObjectDiff> diffViews(SchemaDefinition oldS, SchemaDefinition newS) {
        return diffNamed("VIEW", oldS.getViews(), newS.getViews(), ViewDefinition::getName,
                v -> v.getText() == null ? "" : v.getText().trim());
    }

    private List<ObjectDiff> diffSequences(SchemaDefinition oldS, SchemaDefinition newS) {
        return diffNamed("SEQUENCE", oldS.getSequences(), newS.getSequences(), SequenceDefinition::getName,
                this::sequenceSignature);
    }

    // ------------------------------------------------------------- assinaturas

    private String pkSignature(TableDefinition t) {
        return t.getPrimaryKey() == null ? null : String.join(",", t.getPrimaryKey().getColumns());
    }

    private String constraintSignature(ConstraintDefinition c) {
        return c.getType() + ":" + String.join(",", c.getColumns())
                + (c.getSearchCondition() != null ? ":" + c.getSearchCondition().trim() : "");
    }

    private String indexSignature(IndexDefinition i) {
        return (i.isUnique() ? "UNIQUE:" : "NONUNIQUE:") + String.join(",", i.getColumns());
    }

    private String sequenceSignature(SequenceDefinition s) {
        return "min=%s;max=%s;inc=%s;cache=%s;cycle=%s"
                .formatted(s.getMinValue(), s.getMaxValue(), s.getIncrementBy(), s.getCacheSize(), s.isCycle());
    }

    // -------------------------------------------------------------- utilitarios

    private void addChange(List<FieldChange> target, String field, Object oldValue, Object newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            target.add(new FieldChange(field, str(oldValue), str(newValue)));
        }
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String key(String name) {
        return name == null ? "" : name.toUpperCase();
    }

    private static <T> Map<String, T> index(Collection<T> items, Function<T, String> keyFn) {
        Map<String, T> map = new LinkedHashMap<>();
        for (T item : items) {
            map.put(keyFn.apply(item), item);
        }
        return map;
    }

    private static TreeSet<String> union(Collection<String> a, Collection<String> b) {
        TreeSet<String> all = new TreeSet<>(a);
        all.addAll(b);
        return all;
    }

    private DiffSummary summarize(List<TableDiff> tables, List<ObjectDiff> views, List<ObjectDiff> sequences) {
        int tAdd = 0, tRem = 0, tMod = 0, cAdd = 0, cRem = 0, cMod = 0;
        for (TableDiff t : tables) {
            switch (t.getChangeType()) {
                case ADDED -> tAdd++;
                case REMOVED -> tRem++;
                case MODIFIED -> tMod++;
                default -> { }
            }
            for (ColumnDiff c : t.getColumnDiffs()) {
                switch (c.getChangeType()) {
                    case ADDED -> cAdd++;
                    case REMOVED -> cRem++;
                    case MODIFIED -> cMod++;
                    default -> { }
                }
            }
        }
        int viewsChanged = (int) views.stream().filter(v -> v.getChangeType() != ChangeType.UNCHANGED).count();
        int seqChanged = (int) sequences.stream().filter(s -> s.getChangeType() != ChangeType.UNCHANGED).count();
        return new DiffSummary(tAdd, tRem, tMod, cAdd, cRem, cMod, viewsChanged, seqChanged);
    }
}
