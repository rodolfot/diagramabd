package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.List;

/**
 * Constraint generica (PK, UNIQUE ou CHECK). Foreign keys tem modelo proprio
 * ({@link ForeignKeyDefinition}) por carregarem referencia a outro objeto.
 */
@Value
@Builder
@JsonDeserialize(builder = ConstraintDefinition.ConstraintDefinitionBuilder.class)
public class ConstraintDefinition {

    String name;
    ConstraintType type;
    @Singular
    List<String> columns;
    /** Somente para CHECK. */
    String searchCondition;

    @JsonPOJOBuilder(withPrefix = "")
    public static class ConstraintDefinitionBuilder {
    }
}
