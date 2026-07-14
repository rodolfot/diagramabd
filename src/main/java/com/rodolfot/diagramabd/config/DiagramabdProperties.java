package com.rodolfot.diagramabd.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

/**
 * Configuracao tipada da aplicacao (prefixo {@code diagramabd.*}).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "diagramabd")
public class DiagramabdProperties {

    /** Schema Oracle usado quando o chamador nao informa outro. */
    private String defaultSchema = "BANCOTST_SCH";

    @NestedConfigurationProperty
    private Oracle oracle = new Oracle();

    @NestedConfigurationProperty
    private Snapshot snapshot = new Snapshot();

    @Getter
    @Setter
    public static class Oracle {
        private boolean enabled = true;
        private String url;
        private String username;
        private String password;
        private int maximumPoolSize = 4;
        private long connectionTimeoutMs = 30_000;
    }

    @Getter
    @Setter
    public static class Snapshot {
        @NestedConfigurationProperty
        private Json json = new Json();
        @NestedConfigurationProperty
        private Jpa jpa = new Jpa();

        @Getter
        @Setter
        public static class Json {
            private boolean enabled = true;
            private String directory = "./snapshots";
        }

        @Getter
        @Setter
        public static class Jpa {
            private boolean enabled = true;
        }
    }
}
