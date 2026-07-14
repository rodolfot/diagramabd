package com.rodolfot.diagramabd.domain.diff;

import lombok.Value;

import java.util.List;

/**
 * Diff generico de um objeto identificado por nome (constraint, indice, FK,
 * view, sequence). {@code kind} descreve o tipo ("UNIQUE", "INDEX", "FK"...).
 */
@Value
public class ObjectDiff {
    String kind;
    String name;
    ChangeType changeType;
    List<FieldChange> changes;
}
