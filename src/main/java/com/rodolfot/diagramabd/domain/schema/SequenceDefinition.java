package com.rodolfot.diagramabd.domain.schema;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import lombok.Builder;
import lombok.Value;

import java.math.BigInteger;

@Value
@Builder
@JsonDeserialize(builder = SequenceDefinition.SequenceDefinitionBuilder.class)
public class SequenceDefinition {

    String name;
    BigInteger minValue;
    BigInteger maxValue;
    BigInteger incrementBy;
    Long cacheSize;
    boolean cycle;
    BigInteger lastNumber;

    @JsonPOJOBuilder(withPrefix = "")
    public static class SequenceDefinitionBuilder {
    }
}
