package com.rodolfot.diagramabd.diff;

import com.rodolfot.diagramabd.domain.diff.SchemaDiff;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.snapshot.SnapshotService;
import org.springframework.stereotype.Service;

/**
 * Orquestra comparacoes: resolve snapshots (persistidos ou banco vivo) e delega
 * o diff estrutural ao {@link SchemaComparator}.
 */
@Service
public class DiffService {

    private final SnapshotService snapshotService;
    private final SchemaComparator comparator;

    public DiffService(SnapshotService snapshotService, SchemaComparator comparator) {
        this.snapshotService = snapshotService;
        this.comparator = comparator;
    }

    /** snapshot A vs snapshot B (ambos persistidos). */
    public SchemaDiff compare(String fromId, String toId) {
        DatabaseSchemaSnapshot from = snapshotService.getById(fromId);
        DatabaseSchemaSnapshot to = snapshotService.getById(toId);
        return comparator.compare(from, to);
    }

    /** baseline persistida vs estado atual do banco (sem persistir o atual). */
    public SchemaDiff compareLive(String baselineId, String schema) {
        DatabaseSchemaSnapshot baseline = snapshotService.getById(baselineId);
        DatabaseSchemaSnapshot live = snapshotService.captureLive(schema != null ? schema : baseline.getSchemaName());
        return comparator.compare(baseline, live);
    }
}
