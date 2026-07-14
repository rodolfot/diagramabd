package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.List;

@Value
@Builder
@JsonDeserialize(builder = IndexDefinition.IndexDefinitionBuilder.class)
public class IndexDefinition {

    String name;
    boolean unique;
    String indexType;
    @Singular
    List<String> columns;

    @JsonPOJOBuilder(withPrefix = "")
    public static class IndexDefinitionBuilder {
    }
}
