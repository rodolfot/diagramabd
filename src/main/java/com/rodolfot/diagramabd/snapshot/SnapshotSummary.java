package com.rodolfot.diagramabd.snapshot;

import java.time.Instant;

/**
 * Metadados leves de um snapshot (para listagem, sem carregar o schema inteiro).
 */
public record SnapshotSummary(
        String id,
        String schemaName,
        String label,
        Instant createdAt,
        String databaseVersion,
        int tableCount) {
}
