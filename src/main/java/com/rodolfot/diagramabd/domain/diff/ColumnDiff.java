package com.rodolfot.diagramabd.domain.diff;

import lombok.Value;

import java.util.List;

@Value
public class ColumnDiff {
    String columnName;
    ChangeType changeType;
    List<FieldChange> changes;
}
