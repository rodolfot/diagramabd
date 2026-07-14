package com.rodolfot.diagramabd.snapshot.jpa;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.snapshot.SnapshotStore;
import com.rodolfot.diagramabd.snapshot.SnapshotSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(prefix = "diagramabd.snapshot.jpa", name = "enabled", havingValue = "true", matchIfMissing = true)
public class JpaSnapshotStore implements SnapshotStore {

    private static final Logger log = LoggerFactory.getLogger(JpaSnapshotStore.class);

    private final SnapshotJpaRepository repository;
    private final ObjectMapper objectMapper;

    public JpaSnapshotStore(SnapshotJpaRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return "h2-jpa";
    }

    @Override
    @Transactional
    public void save(DatabaseSchemaSnapshot snapshot) {
        SnapshotEntity e = new SnapshotEntity();
        e.setId(snapshot.getId());
        e.setSchemaName(snapshot.getSchemaName());
        e.setLabel(snapshot.getLabel());
        e.setCreatedAt(snapshot.getCreatedAt());
        e.setDatabaseVersion(snapshot.getDatabaseVersion());
        e.setTableCount(snapshot.getSchema() == null ? 0 : snapshot.getSchema().getTables().size());
        e.setPayloadJson(serialize(snapshot));
        repository.save(e);
        log.info("Snapshot {} persistido no store H2", snapshot.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DatabaseSchemaSnapshot> findById(String id) {
        return repository.findById(id).map(e -> deserialize(e.getPayloadJson()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SnapshotSummary> list() {
        return repository.findAllByOrderByCreatedAtDesc().stream()
                .map(e -> new SnapshotSummary(e.getId(), e.getSchemaName(), e.getLabel(),
                        e.getCreatedAt(), e.getDatabaseVersion(), e.getTableCount()))
                .toList();
    }

    private String serialize(DatabaseSchemaSnapshot snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar snapshot " + snapshot.getId(), e);
        }
    }

    private DatabaseSchemaSnapshot deserialize(String json) {
        try {
            return objectMapper.readValue(json, DatabaseSchemaSnapshot.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao desserializar snapshot", e);
        }
    }
}
