package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.List;

@Value
@Builder
@JsonDeserialize(builder = ViewDefinition.ViewDefinitionBuilder.class)
public class ViewDefinition {

    String name;
    String comment;
    String text;
    @Singular
    List<ColumnDefinition> columns;

    @JsonPOJOBuilder(withPrefix = "")
    public static class ViewDefinitionBuilder {
    }
}
