package com.rodolfot.diagramabd.domain.diff;

import lombok.Value;

/**
 * Contagens agregadas de um {@link SchemaDiff}, para relatorio resumido.
 */
@Value
public class DiffSummary {
    int tablesAdded;
    int tablesRemoved;
    int tablesModified;
    int columnsAdded;
    int columnsRemoved;
    int columnsModified;
    int viewsChanged;
    int sequencesChanged;

    public int totalChanges() {
        return tablesAdded + tablesRemoved + tablesModified
                + columnsAdded + columnsRemoved + columnsModified
                + viewsChanged + sequencesChanged;
    }

    public boolean isEmpty() {
        return totalChanges() == 0;
    }
}
