package com.swift.migrationtool.service;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Service
public class SchemaService {

    private static final Logger logger = LoggerFactory.getLogger(SchemaService.class);

    private final JdbcTemplate targetJdbcTemplate;

    public SchemaService(DataSource targetDataSource) {
        this.targetJdbcTemplate = new JdbcTemplate(targetDataSource);
    }

    public void createSchemaFromScript() {
        try {
            logger.info("Starting schema creation in MCS schema...");

            // Read SQL script
            String sqlScript = readSqlScript("schema/mcs_schema.sql");

            // Split into individual statements
            List<String> statements = parseSqlStatements(sqlScript);

            // Execute each statement
            for (String statement : statements) {
                if (isExecutableStatement(statement)) {
                    try {
                        logger.debug("Executing: {}", abbreviateStatement(statement));
                        targetJdbcTemplate.execute(statement);
                    } catch (Exception e) {
                        logger.warn("Failed to execute statement: {} - Error: {}",
                                abbreviateStatement(statement), e.getMessage());
                        // Continue with next statement
                    }
                }
            }

            logger.info("Schema creation completed successfully");

        } catch (Exception e) {
            logger.error("Failed to create schema", e);
            throw new RuntimeException("Schema creation failed", e);
        }
    }

    private String readSqlScript(String scriptPath) {
        try {
            ClassPathResource resource = new ClassPathResource(scriptPath);
            return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read SQL script: " + scriptPath, e);
        }
    }

    private List<String> parseSqlStatements(String sqlScript) {
        // Remove comments and split by semicolons
        String cleanedScript = sqlScript.replaceAll("--.*$", "") // Remove line comments
                .replaceAll("/\\*.*?\\*/", "") // Remove block comments
                .trim();

        return Arrays.stream(cleanedScript.split(";"))
                .map(String::trim)
                .filter(stmt -> !stmt.isEmpty())
                .toList();
    }

    private boolean isExecutableStatement(String statement) {
        String upperStatement = statement.toUpperCase().trim();
        return upperStatement.startsWith("CREATE") ||
                upperStatement.startsWith("ALTER") ||
                upperStatement.startsWith("DROP") ||
                upperStatement.startsWith("INSERT") ||
                upperStatement.startsWith("COMMENT") ||
                upperStatement.startsWith("BEGIN") ||
                upperStatement.startsWith("COMMIT");
    }

    private String abbreviateStatement(String statement) {
        if (statement.length() > 100) {
            return statement.substring(0, 100) + "...";
        }
        return statement;
    }

    public boolean validateSchema() {
        try {
            // Check if required tables exist
            String[] requiredTables = {"CUSTOMERS", "PRODUCTS", "ORDERS", "ORDER_ITEMS"};

            for (String table : requiredTables) {
                String checkSql = "SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME = ?";
                Long count = targetJdbcTemplate.queryForObject(checkSql, Long.class, table);
                if (count == null || count == 0) {
                    logger.error("Required table {} is missing", table);
                    return false;
                }
            }

            logger.info("All required tables exist in MCS schema");
            return true;

        } catch (Exception e) {
            logger.error("Schema validation failed", e);
            return false;
        }
    }
}