package com.rodolfot.diagramabd.snapshot;

import com.rodolfot.diagramabd.config.DiagramabdProperties;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.extraction.MetadataExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

/**
 * Orquestra o ciclo de vida de snapshots: extrai do Oracle e grava em todos os
 * stores habilitados; le do primeiro store consultavel que responder.
 */
@Service
public class SnapshotService {

    private static final Logger log = LoggerFactory.getLogger(SnapshotService.class);

    private final MetadataExtractor extractor;
    private final List<SnapshotStore> stores;
    private final String defaultSchema;

    public SnapshotService(MetadataExtractor extractor, List<SnapshotStore> stores, DiagramabdProperties props) {
        this.extractor = extractor;
        this.stores = stores;
        this.defaultSchema = props.getDefaultSchema();
        log.info("SnapshotService iniciado com stores: {}", stores.stream().map(SnapshotStore::name).toList());
    }

    /** Tira um snapshot do banco vivo e persiste em todos os stores. */
    public DatabaseSchemaSnapshot takeSnapshot(String schema, String label) {
        String target = StringUtils.hasText(schema) ? schema : defaultSchema;
        DatabaseSchemaSnapshot snapshot = extractor.extract(target, label);
        stores.forEach(store -> {
            try {
                store.save(snapshot);
            } catch (RuntimeException e) {
                log.error("Falha ao salvar snapshot {} no store {}", snapshot.getId(), store.name(), e);
            }
        });
        return snapshot;
    }

    /** Extrai o estado atual SEM persistir (para comparacao "banco vivo"). */
    public DatabaseSchemaSnapshot captureLive(String schema) {
        String target = StringUtils.hasText(schema) ? schema : defaultSchema;
        return extractor.extract(target, "live-" + target);
    }

    public DatabaseSchemaSnapshot getById(String id) {
        return findById(id).orElseThrow(() -> new SnapshotNotFoundException(id));
    }

    public Optional<DatabaseSchemaSnapshot> findById(String id) {
        return stores.stream()
                .filter(SnapshotStore::queryable)
                .map(store -> store.findById(id))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst();
    }

    public List<SnapshotSummary> list() {
        return stores.stream()
                .filter(SnapshotStore::queryable)
                .findFirst()
                .map(SnapshotStore::list)
                .orElse(List.of());
    }
}
