package com.rodolfot.diagramabd.snapshot.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rodolfot.diagramabd.config.DiagramabdProperties;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.snapshot.SnapshotStore;
import com.rodolfot.diagramabd.snapshot.SnapshotSummary;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Persiste cada snapshot como um arquivo JSON versionado em
 * {@code <dir>/<schema>/<timestamp>_<id>.json}. Ordenacao deterministica do
 * modelo (garantida pelo ObjectMapper) torna esses arquivos diff-friendly no git.
 */
@Component
@ConditionalOnProperty(prefix = "diagramabd.snapshot.json", name = "enabled", havingValue = "true", matchIfMissing = true)
public class JsonFileSnapshotStore implements SnapshotStore {

    private static final Logger log = LoggerFactory.getLogger(JsonFileSnapshotStore.class);
    private static final DateTimeFormatter TS =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss").withZone(java.time.ZoneOffset.UTC);

    private final ObjectMapper objectMapper;
    private final Path baseDir;

    public JsonFileSnapshotStore(ObjectMapper objectMapper, DiagramabdProperties props) {
        this.objectMapper = objectMapper;
        this.baseDir = Path.of(props.getSnapshot().getJson().getDirectory());
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(baseDir);
            log.info("JsonFileSnapshotStore ativo em {}", baseDir.toAbsolutePath());
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao criar diretorio de snapshots", e);
        }
    }

    @Override
    public String name() {
        return "json-file";
    }

    @Override
    public void save(DatabaseSchemaSnapshot snapshot) {
        Path dir = baseDir.resolve(safe(snapshot.getSchemaName()));
        Path file = dir.resolve("%s_%s.json".formatted(TS.format(snapshot.getCreatedAt()), snapshot.getId()));
        try {
            Files.createDirectories(dir);
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), snapshot);
            log.info("Snapshot {} salvo em {}", snapshot.getId(), file);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar snapshot JSON " + file, e);
        }
    }

    @Override
    public Optional<DatabaseSchemaSnapshot> findById(String id) {
        return findFile(id).map(this::read);
    }

    @Override
    public List<SnapshotSummary> list() {
        List<SnapshotSummary> summaries = new ArrayList<>();
        try (Stream<Path> files = allJsonFiles()) {
            files.forEach(f -> {
                try {
                    DatabaseSchemaSnapshot s = read(f);
                    summaries.add(toSummary(s));
                } catch (RuntimeException e) {
                    log.warn("Ignorando snapshot ilegivel {}: {}", f, e.getMessage());
                }
            });
        }
        summaries.sort(Comparator.comparing(SnapshotSummary::createdAt).reversed());
        return summaries;
    }

    private Optional<Path> findFile(String id) {
        try (Stream<Path> files = allJsonFiles()) {
            return files.filter(f -> f.getFileName().toString().contains(id)).findFirst();
        }
    }

    private Stream<Path> allJsonFiles() {
        try {
            if (!Files.exists(baseDir)) {
                return Stream.empty();
            }
            return Files.walk(baseDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".json"));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao listar snapshots", e);
        }
    }

    private DatabaseSchemaSnapshot read(Path file) {
        try {
            return objectMapper.readValue(file.toFile(), DatabaseSchemaSnapshot.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler snapshot " + file, e);
        }
    }

    private SnapshotSummary toSummary(DatabaseSchemaSnapshot s) {
        return new SnapshotSummary(s.getId(), s.getSchemaName(), s.getLabel(), s.getCreatedAt(),
                s.getDatabaseVersion(), s.getSchema() == null ? 0 : s.getSchema().getTables().size());
    }

    private static String safe(String schema) {
        return schema == null ? "UNKNOWN" : schema.replaceAll("[^A-Za-z0-9_]", "_");
    }
}
