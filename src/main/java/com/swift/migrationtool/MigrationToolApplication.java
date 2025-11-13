package com.swift.migrationtool;

import com.swift.migrationtool.service.DataMigrationService;
import com.swift.migrationtool.service.SchemaService;
import com.swift.migrationtool.util.DatabaseHealthCheck;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;


@SpringBootApplication
public class MigrationToolApplication {
    private static final Logger logger = LoggerFactory.getLogger(MigrationToolApplication.class);
    public static void main(String[] args) {
        SpringApplication.run(MigrationToolApplication.class, args);
    }
    @Bean
    public CommandLineRunner run(SchemaService schemaService,
                                 DataMigrationService migrationService,
                                 DatabaseHealthCheck healthCheck,
                                 DataSource sourceDataSource,
                                 DataSource targetDataSource) {
        return args -> {
            logger.info("Starting Oracle Database Migration Tool...");

            // Check database connections
            if (!healthCheck.checkSourceDatabase(sourceDataSource) ||
                    !healthCheck.checkTargetDatabase(targetDataSource)) {
                logger.error("Database health check failed. Exiting migration.");
                return;
            }

            try {
                // Step 1: Create schema in MCS
                logger.info("Step 1: Creating schema in MCS database...");
                schemaService.createSchemaFromScript();

                // Step 2: Validate schema
                logger.info("Step 2: Validating schema...");
                if (!schemaService.validateSchema()) {
                    logger.error("Schema validation failed. Exiting migration.");
                    return;
                }

                // Step 3: Cleanup existing data (optional)
                logger.info("Step 3: Cleaning up existing data...");
                migrationService.cleanupTargetData();

                // Step 4: Migrate data
                logger.info("Step 4: Starting data migration...");
                DataMigrationService.MigrationResult result = migrationService.migrateCustomers();

                // Step 5: Report results
                logger.info("Migration completed: {}", result);

            } catch (Exception e) {
                logger.error("Migration failed with error", e);
            }
        };
    }
}
