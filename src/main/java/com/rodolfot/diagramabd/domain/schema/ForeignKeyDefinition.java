package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.List;

/**
 * Chave estrangeira. A assinatura estrutural (colunas de origem -> tabela.colunas
 * de destino) permite detectar renomeacoes no motor de diff.
 */
@Value
@Builder
@JsonDeserialize(builder = ForeignKeyDefinition.ForeignKeyDefinitionBuilder.class)
public class ForeignKeyDefinition {

    String name;
    @Singular
    List<String> columns;
    String referencedTable;
    @Singular
    List<String> referencedColumns;
    String deleteRule;

    /** Assinatura logica independente do nome. */
    public String signature() {
        return String.join(",", columns) + "->" + referencedTable + "(" + String.join(",", referencedColumns) + ")";
    }

    @JsonPOJOBuilder(withPrefix = "")
    public static class ForeignKeyDefinitionBuilder {
    }
}
