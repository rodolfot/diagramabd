package com.rodolfot.diagramabd.domain.diff;

import lombok.Value;

import java.time.Instant;
import java.util.List;

@Value
public class SchemaDiff {
    String schemaName;
    String fromSnapshotId;
    String toSnapshotId;
    Instant generatedAt;
    /** Apenas tabelas com mudanca (UNCHANGED sao omitidas). */
    List<TableDiff> tableDiffs;
    List<ObjectDiff> viewDiffs;
    List<ObjectDiff> sequenceDiffs;
    DiffSummary summary;
}
