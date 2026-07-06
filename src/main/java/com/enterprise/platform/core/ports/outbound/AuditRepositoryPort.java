package com.enterprise.platform.core.ports.outbound;

import com.enterprise.platform.core.domain.model.AuditTransaction;
import java.util.Optional;

/**
 * Outbound data persistence abstraction layer for logging pipeline transaction metrics.
 */
public interface AuditRepositoryPort {

    /**
     * Persists or flushes updated state changes for an execution tracking entry.
     *
     * @param transaction Fully mapped domain tracking reference model.
     * @return Saved instance record back from transaction contexts.
     */
    AuditTransaction save(AuditTransaction transaction);

    /**
     * Resolves an isolated historical execution tracking instance.
     *
     * @param correlationId Tracking primary key.
     * @return Optional containing the domain model if found.
     */
    Optional<AuditTransaction> findByCorrelationId(String correlationId);
}