package com.awe.config;

import com.awe.security.TenantContext;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@Configuration
public class TenantRlsDataSourceConfig {

    @Bean
    @Primary
    public DataSource dataSource(
        @Value("${spring.datasource.url}") String url,
        @Value("${spring.datasource.username}") String username,
        @Value("${spring.datasource.password}") String password,
        @Value("${spring.datasource.hikari.maximum-pool-size:15}") int maxPoolSize,
        @Value("${spring.datasource.hikari.minimum-idle:2}") int minIdle
    ) {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(url);
        cfg.setUsername(username);
        cfg.setPassword(password);
        cfg.setMaximumPoolSize(maxPoolSize);
        cfg.setMinimumIdle(minIdle);
        cfg.setDriverClassName("org.postgresql.Driver");
        HikariDataSource hikari = new HikariDataSource(cfg);

        return new DelegatingDataSource(hikari) {
            @Override
            public Connection getConnection() throws SQLException {
                Connection conn = super.getConnection();
                applyTenantRls(conn);
                return conn;
            }

            @Override
            public Connection getConnection(String user, String pass) throws SQLException {
                Connection conn = super.getConnection(user, pass);
                applyTenantRls(conn);
                return conn;
            }
        };
    }

    private void applyTenantRls(Connection conn) throws SQLException {
        Long tenantId = TenantContext.getTenantId();
        String val = tenantId != null ? tenantId.toString() : "";
        try (PreparedStatement ps = conn.prepareStatement("SELECT set_config('app.current_tenant_id', ?, false)")) {
            ps.setString(1, val);
            ps.execute();
        }
    }
}
