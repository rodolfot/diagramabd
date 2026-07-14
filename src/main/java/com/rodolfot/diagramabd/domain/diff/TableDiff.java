package com.rodolfot.diagramabd.domain.diff;

import lombok.Value;

import java.util.List;

@Value
public class TableDiff {
    String tableName;
    ChangeType changeType;
    /** Mudancas em atributos da propria tabela (ex.: comentario, PK). */
    List<FieldChange> tableChanges;
    List<ColumnDiff> columnDiffs;
    /** Constraints unique/check. */
    List<ObjectDiff> constraintDiffs;
    List<ObjectDiff> foreignKeyDiffs;
    List<ObjectDiff> indexDiffs;

    public boolean hasChanges() {
        return changeType != ChangeType.UNCHANGED;
    }
}
