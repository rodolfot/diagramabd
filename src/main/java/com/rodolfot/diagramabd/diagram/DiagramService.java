package com.rodolfot.diagramabd.diagram;

import com.rodolfot.diagramabd.domain.schema.SchemaDefinition;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Resolve o gerador de diagrama pelo formato solicitado. Novos formatos entram
 * apenas registrando um novo {@link DiagramGenerator} (Open/Closed).
 */
@Service
public class DiagramService {

    private final Map<DiagramFormat, DiagramGenerator> generators;

    public DiagramService(List<DiagramGenerator> generators) {
        this.generators = generators.stream()
                .collect(Collectors.toMap(DiagramGenerator::format, Function.identity()));
    }

    public String render(SchemaDefinition schema, DiagramFormat format, DiagramOptions options) {
        DiagramGenerator generator = generators.get(format);
        if (generator == null) {
            throw new IllegalArgumentException("Formato de diagrama nao suportado: " + format);
        }
        return generator.generate(schema, options);
    }
}
