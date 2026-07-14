package com.rodolfot.diagramabd.snapshot;

public class SnapshotNotFoundException extends RuntimeException {
    public SnapshotNotFoundException(String id) {
        super("Snapshot nao encontrado: " + id);
    }
}
