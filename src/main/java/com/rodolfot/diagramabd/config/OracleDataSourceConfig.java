package com.rodolfot.diagramabd.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import javax.sql.DataSource;

/**
 * Datasource dedicado ao Oracle ALVO. Fica separado do datasource primario (H2)
 * para garantir que a extracao de metadados nunca compartilhe pool com o store
 * interno de snapshots. Read-only por convencao (so consultamos ALL_*).
 */
@Configuration
@EnableConfigurationProperties(DiagramabdProperties.class)
public class OracleDataSourceConfig {

    @Bean(name = "oracleDataSource", destroyMethod = "close")
    public DataSource oracleDataSource(DiagramabdProperties props) {
        DiagramabdProperties.Oracle o = props.getOracle();
        HikariConfig cfg = new HikariConfig();
        cfg.setPoolName("oracle-metadata-pool");
        cfg.setJdbcUrl(o.getUrl());
        cfg.setUsername(o.getUsername());
        cfg.setPassword(o.getPassword());
        cfg.setMaximumPoolSize(o.getMaximumPoolSize());
        cfg.setConnectionTimeout(o.getConnectionTimeoutMs());
        cfg.setReadOnly(true);
        cfg.setAutoCommit(true);
        return new HikariDataSource(cfg);
    }

    @Bean(name = "oracleJdbcTemplate")
    public JdbcTemplate oracleJdbcTemplate(DataSource oracleDataSource) {
        return new JdbcTemplate(oracleDataSource);
    }

    @Bean(name = "oracleNamedJdbcTemplate")
    public NamedParameterJdbcTemplate oracleNamedJdbcTemplate(JdbcTemplate oracleJdbcTemplate) {
        return new NamedParameterJdbcTemplate(oracleJdbcTemplate);
    }
}
