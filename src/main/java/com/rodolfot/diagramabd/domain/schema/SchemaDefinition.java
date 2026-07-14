package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.List;
import java.util.Optional;

@Value
@Builder
@JsonDeserialize(builder = SchemaDefinition.SchemaDefinitionBuilder.class)
public class SchemaDefinition {

    String name;
    @Singular
    List<TableDefinition> tables;
    @Singular
    List<ViewDefinition> views;
    @Singular
    List<SequenceDefinition> sequences;

    public Optional<TableDefinition> table(String tableName) {
        return tables.stream().filter(t -> t.getName().equalsIgnoreCase(tableName)).findFirst();
    }

    @JsonPOJOBuilder(withPrefix = "")
    public static class SchemaDefinitionBuilder {
    }
}
