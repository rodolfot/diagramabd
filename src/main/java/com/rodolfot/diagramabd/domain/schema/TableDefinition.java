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
@JsonDeserialize(builder = TableDefinition.TableDefinitionBuilder.class)
public class TableDefinition {

    String name;
    String comment;
    @Singular
    List<ColumnDefinition> columns;
    /** PK como constraint; pode ser nulo em tabelas sem PK. */
    ConstraintDefinition primaryKey;
    @Singular
    List<ForeignKeyDefinition> foreignKeys;
    @Singular
    List<ConstraintDefinition> uniqueConstraints;
    @Singular
    List<ConstraintDefinition> checkConstraints;
    @Singular
    List<IndexDefinition> indexes;

    public Optional<ColumnDefinition> column(String columnName) {
        return columns.stream().filter(c -> c.getName().equalsIgnoreCase(columnName)).findFirst();
    }

    /** True se a coluna faz parte da PK. */
    public boolean isPrimaryKeyColumn(String columnName) {
        return primaryKey != null
                && primaryKey.getColumns().stream().anyMatch(c -> c.equalsIgnoreCase(columnName));
    }

    /** True se a coluna participa de alguma FK. */
    public boolean isForeignKeyColumn(String columnName) {
        return foreignKeys.stream()
                .flatMap(fk -> fk.getColumns().stream())
                .anyMatch(c -> c.equalsIgnoreCase(columnName));
    }

    @JsonPOJOBuilder(withPrefix = "")
    public static class TableDefinitionBuilder {
    }
}
