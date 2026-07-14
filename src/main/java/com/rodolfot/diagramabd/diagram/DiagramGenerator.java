package com.rodolfot.diagramabd.diagram;

import com.rodolfot.diagramabd.domain.schema.SchemaDefinition;

/**
 * Gera uma representacao textual/serializada de um schema. Cada implementacao
 * declara seu {@link DiagramFormat}; o {@code DiagramService} escolhe por formato.
 */
public interface DiagramGenerator {

    DiagramFormat format();

    String generate(SchemaDefinition schema, DiagramOptions options);
}
