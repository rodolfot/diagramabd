package com.rodolfot.diagramabd.api;

import com.rodolfot.diagramabd.api.dto.TakeSnapshotResponse;
import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;
import com.rodolfot.diagramabd.snapshot.SnapshotService;
import com.rodolfot.diagramabd.snapshot.SnapshotSummary;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/snapshots")
public class SnapshotController {

    private final SnapshotService snapshotService;

    public SnapshotController(SnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    /** Tira um snapshot do banco agora e persiste. */
    @PostMapping
    public ResponseEntity<TakeSnapshotResponse> take(
            @RequestParam(required = false) String schema,
            @RequestParam(required = false) String label) {
        DatabaseSchemaSnapshot snapshot = snapshotService.takeSnapshot(schema, label);
        return ResponseEntity.status(HttpStatus.CREATED).body(TakeSnapshotResponse.from(snapshot));
    }

    @GetMapping
    public List<SnapshotSummary> list() {
        return snapshotService.list();
    }

    @GetMapping("/{id}")
    public DatabaseSchemaSnapshot get(@PathVariable String id) {
        return snapshotService.getById(id);
    }
}
