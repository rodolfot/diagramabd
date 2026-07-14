package com.rodolfot.diagramabd.domain.schema;

/**
 * Tipos de constraint mapeados a partir de {@code ALL_CONSTRAINTS.constraint_type}.
 */
public enum ConstraintType {
    PRIMARY_KEY,
    UNIQUE,
    FOREIGN_KEY,
    CHECK;

    /** Converte o codigo de uma letra do Oracle (P/U/R/C). */
    public static ConstraintType fromOracleCode(String code) {
        if (code == null) {
            return null;
        }
        return switch (code.trim().toUpperCase()) {
            case "P" -> PRIMARY_KEY;
            case "U" -> UNIQUE;
            case "R" -> FOREIGN_KEY;
            case "C" -> CHECK;
            default -> null;
        };
    }
}
