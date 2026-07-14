package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Value;

/**
 * Uma coluna de tabela. {@code length} aplica-se a tipos char; {@code precision}
 * e {@code scale} a tipos numericos.
 */
@Value
@Builder
@JsonDeserialize(builder = ColumnDefinition.ColumnDefinitionBuilder.class)
public class ColumnDefinition {

    String name;
    int position;
    String dataType;
    Integer length;
    Integer precision;
    Integer scale;
    boolean nullable;
    String defaultValue;
    String comment;

    /** Tipo "renderizavel" completo, ex.: VARCHAR2(120), NUMBER(15,2). */
    public String renderType() {
        if (dataType == null) {
            return "?";
        }
        String t = dataType.toUpperCase();
        if (precision != null && precision > 0) {
            return scale != null && scale > 0
                    ? "%s(%d,%d)".formatted(t, precision, scale)
                    : "%s(%d)".formatted(t, precision);
        }
        boolean charType = t.contains("CHAR");
        if (charType && length != null && length > 0) {
            return "%s(%d)".formatted(t, length);
        }
        return t;
    }

    @JsonPOJOBuilder(withPrefix = "")
    public static class ColumnDefinitionBuilder {
    }
}
