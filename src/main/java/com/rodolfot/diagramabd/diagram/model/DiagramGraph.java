package com.rodolfot.diagramabd.diagram.model;

import java.util.List;

/**
 * Modelo de grafo consumido pela futura UI interativa: cada no e uma tabela
 * (com colunas e flags para render clicavel) e cada aresta e uma FK.
 */
public record DiagramGraph(
        String schemaName,
        List<DiagramNode> nodes,
        List<DiagramEdge> edges) {

    public record DiagramNode(
            String id,
            String table,
            String comment,
            List<DiagramColumn> columns) {
    }

    public record DiagramColumn(
            String name,
            String type,
            boolean primaryKey,
            boolean foreignKey,
            boolean nullable,
            String comment) {
    }

    public record DiagramEdge(
            String id,
            String name,
            String from,
            String to,
            List<String> fromColumns,
            List<String> toColumns) {
    }
}
