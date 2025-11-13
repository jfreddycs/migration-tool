package com.swift.migrationtool.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class DatabaseHealthCheck {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseHealthCheck.class);

    public boolean checkSourceDatabase(DataSource dataSource) {
        return checkDatabase(dataSource, "Source");
    }

    public boolean checkTargetDatabase(DataSource dataSource) {
        return checkDatabase(dataSource, "Target");
    }

    private boolean checkDatabase(DataSource dataSource, String databaseName) {
        try {
            JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
            Integer result = jdbcTemplate.queryForObject("SELECT 1 FROM DUAL", Integer.class);
            boolean healthy = result != null && result == 1;

            if (healthy) {
                logger.info("{} database connection is healthy", databaseName);
            } else {
                logger.error("{} database health check failed", databaseName);
            }

            return healthy;

        } catch (Exception e) {
            logger.error("{} database health check failed: {}", databaseName, e.getMessage());
            return false;
        }
    }
}
