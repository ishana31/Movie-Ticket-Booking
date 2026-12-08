package com.MovieMatic;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.test.context.ContextConfigurationAttributes;
import org.springframework.test.context.ContextCustomizer;
import org.springframework.test.context.ContextCustomizerFactory;
import org.springframework.test.context.MergedContextConfiguration;

public class TestDatabaseContextCustomizerFactory implements ContextCustomizerFactory {

    @Override
    public ContextCustomizer createContextCustomizer(
            Class<?> testClass,
            List<ContextConfigurationAttributes> configAttributes) {
        return new OfflineDatabaseContextCustomizer();
    }

    private static final class OfflineDatabaseContextCustomizer implements ContextCustomizer {

        @Override
        public void customizeContext(ConfigurableApplicationContext context, MergedContextConfiguration mergedConfig) {
            ConfigurableEnvironment env = context.getEnvironment();
            String jdbcUrl = env.getProperty("spring.datasource.url", "");
            if (!jdbcUrl.startsWith("jdbc:postgresql:")) {
                return;
            }
            if (isDatabaseReachable(jdbcUrl)) {
                return;
            }

            Map<String, Object> overrides = new LinkedHashMap<>();
            overrides.put("spring.jpa.hibernate.ddl-auto", "none");
            overrides.put("spring.jpa.generate-ddl", "false");
            overrides.put("spring.jpa.database-platform", "org.hibernate.dialect.PostgreSQLDialect");
            overrides.put("spring.jpa.properties.hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
            overrides.put("spring.jpa.properties.hibernate.hbm2ddl.auto", "none");
            overrides.put("spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access", "false");
            overrides.put("spring.jpa.properties.jakarta.persistence.database-product-name", "PostgreSQL");
            overrides.put("spring.jpa.properties.jakarta.persistence.database-major-version", "16");
            overrides.put("spring.sql.init.mode", "never");
            overrides.put("spring.datasource.hikari.initialization-fail-timeout", "-1");

            env.getPropertySources().addFirst(new MapPropertySource("offlineTestJpaOverrides", overrides));
        }

        private boolean isDatabaseReachable(String jdbcUrl) {
            try {
                URI uri = URI.create(jdbcUrl.substring("jdbc:".length()));
                String host = uri.getHost() != null ? uri.getHost() : "localhost";
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(host, port), 200);
                    return true;
                }
            } catch (Exception ex) {
                return false;
            }
        }

        @Override
        public boolean equals(Object other) {
            return other != null && getClass() == other.getClass();
        }

        @Override
        public int hashCode() {
            return getClass().hashCode();
        }
    }
}
