package com.rodolfot.diagramabd.domain.diff;

import lombok.Value;

/**
 * Alteracao de um unico atributo. Valores serializados como String para um diff
 * legivel e homogeneo, independente do tipo Java original.
 */
@Value
public class FieldChange {
    String field;
    String oldValue;
    String newValue;
}
