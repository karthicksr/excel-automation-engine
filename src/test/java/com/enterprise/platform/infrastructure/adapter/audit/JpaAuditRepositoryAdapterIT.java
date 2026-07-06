package com.enterprise.platform.infrastructure.adapter.audit;

import com.enterprise.platform.core.domain.model.AuditTransaction;
import com.enterprise.platform.core.domain.valueobject.AuditEvent;
import com.enterprise.platform.core.domain.valueobject.AuditStatus;
import com.enterprise.platform.infrastructure.adapter.audit.repository.SpringDataMysqlAuditRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.util.Optional;
import java.util.UUID;

/**
 * Integration Test Suite evaluating data layers against a live database instance using Testcontainers[cite: 1, 3].
 */
@SpringBootTest
@Testcontainers
class JpaAuditRepositoryAdapterIT {

    @Container
    private static final MySQLContainer<?> mysqlContainer = new MySQLContainer<>("mysql:8.0.36")
            .withDatabaseName("test_automation_db")
            .withUsername("test_user")
            .withPassword("test_password");

    @Autowired
    private JpaAuditRepositoryAdapter auditRepositoryAdapter;

    @Autowired
    private SpringDataMysqlAuditRepository lowLevelJpaRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // Bind properties to point the datasource driver directly onto our ephemeral test container
        registry.add("spring.datasource.url", mysqlContainer::getJdbcUrl);
        registry.add("spring.datasource.username", mysqlContainer::getUsername);
        registry.add("spring.datasource.password", mysqlContainer::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Test
    void testSaveAndRetrieveAuditTransactionPipelineRecord() {
        String testCorrelationId = UUID.randomUUID().toString();
        String testRequestId = UUID.randomUUID().toString();
        
        AuditTransaction txDomainModel = new AuditTransaction(
            testCorrelationId,
            testRequestId,
            "tester@corporate.com",
            "INTEGRATION TEST PIPELINE RUN RUNNER",
            "localhost_test_node",
            "2026.1.0"
        );
        txDomainModel.setOriginalSharePointUrl("https://enterprise.sharepoint.com/sites/TestFile.xlsx");
        txDomainModel.updateStatus(AuditStatus.PROCESSING, AuditEvent.SHAREPOINT_DOWNLOAD_STARTED);

        // Execute save through port adapter abstraction layer
        auditRepositoryAdapter.save(txDomainModel);

        // Verify isolation parameters and tracking parameters
        Optional<AuditTransaction> recoveredWrapper = auditRepositoryAdapter.findByCorrelationId(testCorrelationId);
        
        Assertions.assertTrue(recoveredWrapper.isPresent(), "The saved audit tracking entry should be recoverable from the datastore.");
        AuditTransaction recoveredModel = recoveredWrapper.get();
        
        Assertions.assertEquals(testCorrelationId, recoveredModel.getCorrelationId());
        Assertions.assertEquals(testRequestId, recoveredModel.getRequestId());
        Assertions.assertEquals(AuditStatus.PROCESSING, recoveredModel.getAuditStatus());
        Assertions.assertEquals(AuditEvent.SHAREPOINT_DOWNLOAD_STARTED, recoveredModel.getAuditEvent());
        Assertions.assertEquals("tester@corporate.com", recoveredModel.getSenderEmail());
        
        // Assert record manipulation bounds
        recoveredModel.updateStatus(AuditStatus.COMPLETED, AuditEvent.SUCCESS);
        recoveredModel.setProcessedSharePointUrl("https://enterprise.sharepoint.com/sites/OutputSlice.xlsx");
        auditRepositoryAdapter.save(recoveredModel);

        Optional<AuditTransaction> updatedWrapper = auditRepositoryAdapter.findByCorrelationId(testCorrelationId);
        Assertions.assertEquals(AuditStatus.COMPLETED, updatedWrapper.get().getAuditStatus());
        Assertions.assertEquals("https://enterprise.sharepoint.com/sites/OutputSlice.xlsx", updatedWrapper.get().getProcessedSharePointUrl());
    }
}