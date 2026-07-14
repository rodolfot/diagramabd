package com.rodolfot.diagramabd.api.dto;

import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;

import java.time.Instant;

/**
 * Resposta enxuta ao criar um snapshot (nao devolve o schema inteiro).
 */
public record TakeSnapshotResponse(
        String id,
        String schemaName,
        String label,
        Instant createdAt,
        String databaseVersion,
        int tableCount) {

    public static TakeSnapshotResponse from(DatabaseSchemaSnapshot s) {
        int tables = s.getSchema() == null ? 0 : s.getSchema().getTables().size();
        return new TakeSnapshotResponse(s.getId(), s.getSchemaName(), s.getLabel(),
                s.getCreatedAt(), s.getDatabaseVersion(), tables);
    }
}
