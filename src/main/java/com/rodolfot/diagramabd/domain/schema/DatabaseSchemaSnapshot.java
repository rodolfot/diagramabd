package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;

/**
 * "Foto" completa e imutavel da estrutura de um schema num instante.
 * E a unidade que persistimos e comparamos.
 */
@Value
@Builder
@JsonDeserialize(builder = DatabaseSchemaSnapshot.DatabaseSchemaSnapshotBuilder.class)
public class DatabaseSchemaSnapshot {

    String id;
    String schemaName;
    String label;
    Instant createdAt;
    String databaseVersion;
    String generatedBy;
    SchemaDefinition schema;

    @JsonPOJOBuilder(withPrefix = "")
    public static class DatabaseSchemaSnapshotBuilder {
    }
}
