package com.rodolfot.diagramabd.diagram;

import lombok.Builder;
import lombok.Value;

/**
 * Opcoes de geracao de diagrama.
 * {@code mode} controla resumido (so tabelas + PK/FK) vs detalhado (todas as
 * colunas). {@code tableNameFilter} permite visao segmentada por modulo/dominio
 * (prefixo case-insensitive; null = todas).
 */
@Value
@Builder
public class DiagramOptions {

    public enum Mode {SUMMARY, DETAILED}

    @Builder.Default
    Mode mode = Mode.DETAILED;
    @Builder.Default
    boolean includeViews = false;
    String tableNameFilter;

    public boolean detailed() {
        return mode == Mode.DETAILED;
    }

    public boolean accepts(String tableName) {
        return tableNameFilter == null || tableNameFilter.isBlank()
                || tableName.toUpperCase().startsWith(tableNameFilter.toUpperCase());
    }

    public static DiagramOptions defaults() {
        return DiagramOptions.builder().build();
    }
}
