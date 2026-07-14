package com.rodolfot.diagramabd.snapshot.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Persistencia relacional (H2) do snapshot: colunas indexaveis para consulta
 * rapida + payload JSON completo em CLOB. E a abordagem "hibrida" — evita
 * normalizar todo o metamodelo em dezenas de tabelas mantendo consultabilidade.
 */
@Entity
@Table(name = "snapshot", indexes = {
        @Index(name = "ix_snapshot_schema", columnList = "schema_name"),
        @Index(name = "ix_snapshot_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
public class SnapshotEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "schema_name", nullable = false, length = 128)
    private String schemaName;

    @Column(length = 256)
    private String label;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "database_version", length = 256)
    private String databaseVersion;

    @Column(name = "table_count")
    private int tableCount;

    @Lob
    @Column(name = "payload_json", nullable = false)
    private String payloadJson;
}
