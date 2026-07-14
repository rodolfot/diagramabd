package com.rodolfot.diagramabd.config;

import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Datasource PRIMARIO (H2) do store interno de snapshots. Declarado
 * explicitamente porque, ao definirmos o {@code oracleDataSource} manualmente,
 * a auto-configuracao do Spring Boot deixa de criar o datasource padrao — e o
 * JPA precisa de um datasource @Primary. Usa {@link DataSourceProperties} para
 * que o binding relaxado de {@code spring.datasource.url} funcione corretamente.
 */
@Configuration
public class StoreDataSourceConfig {

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource")
    public DataSourceProperties dataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    public DataSource dataSource(DataSourceProperties dataSourceProperties) {
        return dataSourceProperties.initializeDataSourceBuilder().build();
    }
}
