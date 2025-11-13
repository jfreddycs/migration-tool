package com.swift.migrationtool.service;


import com.swift.migrationtool.entity.source.SourceCustomer;
import com.swift.migrationtool.entity.target.TargetCustomer;
import com.swift.migrationtool.repository.source.SourceCustomerRepository;
import com.swift.migrationtool.repository.target.TargetCustomerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class DataMigrationService {

    private static final Logger logger = LoggerFactory.getLogger(DataMigrationService.class);

    private final SourceCustomerRepository sourceCustomerRepository;
    private final TargetCustomerRepository targetCustomerRepository;

    @Value("${migration.batch-size:1000}")
    private int batchSize;

    public DataMigrationService(SourceCustomerRepository sourceCustomerRepository,
                                TargetCustomerRepository targetCustomerRepository) {
        this.sourceCustomerRepository = sourceCustomerRepository;
        this.targetCustomerRepository = targetCustomerRepository;
    }

    @Transactional(transactionManager = "targetTransactionManager")
    public MigrationResult migrateCustomers() {
        logger.info("Starting customer migration with batch size: {}", batchSize);

        long totalSourceRecords = sourceCustomerRepository.countAllCustomers();
        long migratedRecords = 0;
        long failedRecords = 0;
        List<String> errors = new ArrayList<>();

        int page = 0;
        boolean hasMoreRecords = true;

        while (hasMoreRecords) {
            Pageable pageable = PageRequest.of(page, batchSize);
            List<SourceCustomer> sourceCustomers = sourceCustomerRepository.findAllOrderedById();

            if (sourceCustomers.isEmpty()) {
                hasMoreRecords = false;
                continue;
            }

            List<TargetCustomer> targetCustomers = new ArrayList<>();

            for (SourceCustomer source : sourceCustomers) {
                try {
                    TargetCustomer target = convertCustomer(source);
                    targetCustomers.add(target);
                } catch (Exception e) {
                    failedRecords++;
                    String error = String.format("Failed to convert customer ID %s: %s",
                            source.getCustomerId(), e.getMessage());
                    errors.add(error);
                    logger.warn(error);
                }
            }

            if (!targetCustomers.isEmpty()) {
                try {
                    targetCustomerRepository.saveAll(targetCustomers);
                    migratedRecords += targetCustomers.size();
                    logger.info("Migrated batch {}. Total migrated: {}/{}",
                            page + 1, migratedRecords, totalSourceRecords);
                } catch (Exception e) {
                    failedRecords += targetCustomers.size();
                    String error = String.format("Failed to save batch %d: %s", page + 1, e.getMessage());
                    errors.add(error);
                    logger.error(error);
                }
            }

            page++;

            // Small delay to prevent overwhelming the database
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        MigrationResult result = new MigrationResult(
                totalSourceRecords, migratedRecords, failedRecords, errors
        );

        logger.info("Customer migration completed: {}", result);
        return result;
    }

    private TargetCustomer convertCustomer(SourceCustomer source) {
        TargetCustomer target = new TargetCustomer();

        // Map fields from source to target
        target.setCustomerCode(source.getCustomerCode());
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
        target.setEmail(source.getEmail());
        target.setPhone(source.getPhone());
        target.setAddress(source.getAddress());
        target.setCity(source.getCity());
        target.setState(source.getState());
        target.setZipCode(source.getZipCode());

        // Handle dates
        if (source.getCreatedDate() != null) {
            target.setCreatedDate(source.getCreatedDate());
        }
        target.setUpdatedDate(LocalDateTime.now());

        // Handle status mapping
        if (source.getStatus() != null) {
            target.setStatus(mapStatus(source.getStatus()));
        }

        return target;
    }

    private String mapStatus(String sourceStatus) {
        if (sourceStatus == null) return "ACTIVE";

        return switch (sourceStatus.toUpperCase()) {
            case "A", "ACTIVE", "1" -> "ACTIVE";
            case "I", "INACTIVE", "0" -> "INACTIVE";
            case "D", "DELETED" -> "DELETED";
            default -> "ACTIVE";
        };
    }

    @Transactional(transactionManager = "targetTransactionManager")
    public void cleanupTargetData() {
        logger.info("Cleaning up existing data in target tables...");
        try {
            targetCustomerRepository.deleteAllCustomers();
            logger.info("Target data cleanup completed");
        } catch (Exception e) {
            logger.error("Failed to cleanup target data", e);
            throw new RuntimeException("Data cleanup failed", e);
        }
    }

    public static class MigrationResult {
        private final long totalRecords;
        private final long migratedRecords;
        private final long failedRecords;
        private final List<String> errors;

        public MigrationResult(long totalRecords, long migratedRecords,
                               long failedRecords, List<String> errors) {
            this.totalRecords = totalRecords;
            this.migratedRecords = migratedRecords;
            this.failedRecords = failedRecords;
            this.errors = errors;
        }

        // Getters
        public long getTotalRecords() { return totalRecords; }
        public long getMigratedRecords() { return migratedRecords; }
        public long getFailedRecords() { return failedRecords; }
        public List<String> getErrors() { return errors; }
        public double getSuccessRate() {
            return totalRecords > 0 ? (double) migratedRecords / totalRecords * 100 : 0;
        }

        @Override
        public String toString() {
            return String.format("MigrationResult{total=%d, migrated=%d, failed=%d, successRate=%.2f%%}",
                    totalRecords, migratedRecords, failedRecords, getSuccessRate());
        }
    }
}
