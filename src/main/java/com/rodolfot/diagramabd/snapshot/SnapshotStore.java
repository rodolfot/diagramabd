package com.rodolfot.diagramabd.snapshot;

import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;

import java.util.List;
import java.util.Optional;

/**
 * Backend de persistencia de snapshots. Multiplas implementacoes coexistem
 * (JSON em arquivo, H2 relacional); o {@link SnapshotService} escreve em todas
 * as habilitadas e le da primeira que responder.
 */
public interface SnapshotStore {

    /** Nome curto do backend, p/ logs e diagnostico. */
    String name();

    /** True se este store deve ser usado como fonte de leitura/listagem. */
    default boolean queryable() {
        return true;
    }

    void save(DatabaseSchemaSnapshot snapshot);

    Optional<DatabaseSchemaSnapshot> findById(String id);

    List<SnapshotSummary> list();
}
