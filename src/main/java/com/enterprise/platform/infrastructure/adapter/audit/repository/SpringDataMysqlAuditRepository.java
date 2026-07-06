package com.enterprise.platform.infrastructure.adapter.audit.repository;

import com.enterprise.platform.infrastructure.adapter.audit.entity.JpaAuditTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

/**
 * Low-level relational database querying layer execution contract powered by Spring Data Frameworks.
 */
@Repository
public interface SpringDataMysqlAuditRepository extends JpaRepository<JpaAuditTransactionEntity, Long> {

    /**
     * Resolves a historical audit database tracking row matched precisely against a target Correlation ID string.
     *
     * @param correlationId Unique tracking baseline transaction key.
     * @return Optional wrapper holding the matching database entity row.
     */
    Optional<JpaAuditTransactionEntity> findByCorrelationId(String correlationId);
}