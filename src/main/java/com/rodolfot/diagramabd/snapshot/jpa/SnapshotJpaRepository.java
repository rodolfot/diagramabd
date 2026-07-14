package com.rodolfot.diagramabd.snapshot.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SnapshotJpaRepository extends JpaRepository<SnapshotEntity, String> {

    List<SnapshotEntity> findAllByOrderByCreatedAtDesc();
}
