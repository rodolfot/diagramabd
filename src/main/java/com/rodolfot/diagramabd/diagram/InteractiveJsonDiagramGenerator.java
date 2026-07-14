package com.rodolfot.diagramabd.diagram;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rodolfot.diagramabd.diagram.model.DiagramGraph;
import com.rodolfot.diagramabd.domain.schema.ForeignKeyDefinition;
import com.rodolfot.diagramabd.domain.schema.SchemaDefinition;
import com.rodolfot.diagramabd.domain.schema.TableDefinition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Gera o grafo (nos/arestas) em JSON. E o formato que a UI interativa consome
 * para clicar em tabelas, ver detalhes e filtrar por dominio.
 */
@Component
public class InteractiveJsonDiagramGenerator implements DiagramGenerator {

    private final ObjectMapper objectMapper;

    public InteractiveJsonDiagramGenerator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public DiagramFormat format() {
        return DiagramFormat.JSON;
    }

    public DiagramGraph buildGraph(SchemaDefinition schema, DiagramOptions options) {
        List<DiagramGraph.DiagramNode> nodes = new ArrayList<>();
        List<DiagramGraph.DiagramEdge> edges = new ArrayList<>();

        for (TableDefinition table : schema.getTables()) {
            if (!options.accepts(table.getName())) {
                continue;
            }
            List<DiagramGraph.DiagramColumn> columns = table.getColumns().stream()
                    .map(col -> new DiagramGraph.DiagramColumn(
                            col.getName(),
                            col.renderType(),
                            table.isPrimaryKeyColumn(col.getName()),
                            table.isForeignKeyColumn(col.getName()),
                            col.isNullable(),
                            col.getComment()))
                    .toList();
            nodes.add(new DiagramGraph.DiagramNode(table.getName(), table.getName(), table.getComment(),
                    options.detailed() ? columns : List.of()));

            for (ForeignKeyDefinition fk : table.getForeignKeys()) {
                if (fk.getReferencedTable() == null || !options.accepts(fk.getReferencedTable())) {
                    continue;
                }
                edges.add(new DiagramGraph.DiagramEdge(
                        fk.getName(), fk.getName(),
                        table.getName(), fk.getReferencedTable(),
                        fk.getColumns(), fk.getReferencedColumns()));
            }
        }
        return new DiagramGraph(schema.getName(), nodes, edges);
    }

    @Override
    public String generate(SchemaDefinition schema, DiagramOptions options) {
        try {
            return objectMapper.writeValueAsString(buildGraph(schema, options));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar diagrama JSON", e);
        }
    }
}
