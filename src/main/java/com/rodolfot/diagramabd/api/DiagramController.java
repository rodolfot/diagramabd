package com.rodolfot.diagramabd.api;

import com.rodolfot.diagramabd.diagram.DiagramFormat;
import com.rodolfot.diagramabd.diagram.DiagramOptions;
import com.rodolfot.diagramabd.diagram.DiagramService;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.snapshot.SnapshotService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/diagram")
public class DiagramController {

    private final SnapshotService snapshotService;
    private final DiagramService diagramService;

    public DiagramController(SnapshotService snapshotService, DiagramService diagramService) {
        this.snapshotService = snapshotService;
        this.diagramService = diagramService;
    }

    @GetMapping
    public ResponseEntity<String> diagram(
            @RequestParam String snapshotId,
            @RequestParam(defaultValue = "MERMAID") DiagramFormat format,
            @RequestParam(defaultValue = "DETAILED") DiagramOptions.Mode mode,
            @RequestParam(required = false) String filter,
            @RequestParam(defaultValue = "false") boolean includeViews) {

        DatabaseSchemaSnapshot snapshot = snapshotService.getById(snapshotId);
        DiagramOptions options = DiagramOptions.builder()
                .mode(mode)
                .tableNameFilter(filter)
                .includeViews(includeViews)
                .build();

        String body = diagramService.render(snapshot.getSchema(), format, options);
        MediaType contentType = format == DiagramFormat.JSON ? MediaType.APPLICATION_JSON : MediaType.TEXT_PLAIN;
        return ResponseEntity.ok().contentType(contentType).body(body);
    }
}
