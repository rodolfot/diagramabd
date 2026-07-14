package com.rodolfot.diagramabd.extraction;

import com.rodolfot.diagramabd.domain.schema.DatabaseSchemaSnapshot;

/**
 * Abstracao de leitura de metadados. Depende apenas do modelo de dominio, nunca
 * de JDBC no contrato -> permite implementacoes para outros SGBDs no futuro.
 */
public interface MetadataExtractor {

    /**
     * Le a estrutura completa do schema e monta um snapshot ja identificado
     * (id/createdAt/version preenchidos).
     *
     * @param schemaName owner Oracle (case-insensitive; normalizado para upper)
     * @param label      rotulo humano opcional do snapshot
     */
    DatabaseSchemaSnapshot extract(String schemaName, String label);
}
