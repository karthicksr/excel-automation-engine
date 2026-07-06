package com.enterprise.platform.infrastructure.adapter.audit;

import com.enterprise.platform.core.domain.model.AuditTransaction;
import com.enterprise.platform.core.ports.outbound.AuditRepositoryPort;
import com.enterprise.platform.infrastructure.adapter.audit.entity.JpaAuditTransactionEntity;
import com.enterprise.platform.infrastructure.adapter.audit.repository.SpringDataMysqlAuditRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

/**
 * Concrete Infrastructure Outbound Interface Adapter converting pure domain data transitions 
 * into relational structural mapping executions handled by JPA persistence managers.
 */
@Component
public class JpaAuditRepositoryAdapter implements AuditRepositoryPort {

    private final SpringDataMysqlAuditRepository databaseRepository;

    /**
     * Instantiates the out-port mapping adapter explicitly utilizing Constructor Injection.
     * Field-based injection patterns are systematically omitted to guarantee unit testing capabilities.
     */
    public JpaAuditRepositoryAdapter(SpringDataMysqlAuditRepository databaseRepository) {
        this.databaseRepository = databaseRepository;
    }

    @Override
    @Transactional
    public AuditTransaction save(AuditTransaction domainModel) {
        // Resolve existing row if present or map out a brand-new entity wrapper baseline
        JpaAuditTransactionEntity databaseEntity = databaseRepository
            .findByCorrelationId(domainModel.getCorrelationId())
            .orElseGet(JpaAuditTransactionEntity::new);

        // Explicitly map mutable values across boundaries to insulate domain properties
        mapDomainToEntity(domainModel, databaseEntity);

        JpaAuditTransactionEntity savedRecord = databaseRepository.save(databaseEntity);
        return mapEntityToDomain(savedRecord);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AuditTransaction> findByCorrelationId(String correlationId) {
        return databaseRepository.findByCorrelationId(correlationId)
            .map(this::mapEntityToDomain);
    }

    private void mapDomainToEntity(AuditTransaction source, JpaAuditTransactionEntity target) {
        target.setCorrelationId(source.getCorrelationId());
        target.setRequestId(source.getRequestId());
        target.setSenderEmail(source.getSenderEmail());
        target.setSubjectLine(source.getSubjectLine());
        target.setOriginalSharePointUrl(source.getOriginalSharePointUrl());
        target.setProcessedSharePointUrl(source.getProcessedSharePointUrl());
        target.setAuditStatus(source.getAuditStatus());
        target.setAuditEvent(source.getAuditEvent());
        target.setErrorCode(source.getErrorCode());
        target.setErrorMessage(source.getErrorMessage());
        target.setLlmPrompt(source.getLlmPrompt());
        target.setLlmResponse(source.getLlmResponse());
        target.setFilterJson(source.getFilterJson());
        target.setRowsRead(source.getRowsRead());
        target.setRowsFiltered(source.getRowsFiltered());
        target.setDownloadDurationMs(source.getDownloadDurationMs());
        target.setUploadDurationMs(source.getUploadDurationMs());
        target.setTotalExecutionTimeMs(source.getTotalExecutionTimeMs());
        target.setHostName(source.getHostName());
        target.setApplicationVersion(source.getApplicationVersion());
        target.setRetryCount(source.getRetryCount());
        target.setCreatedTime(source.getCreatedTime());
        target.setUpdatedTime(source.getUpdatedTime());
    }

    private AuditTransaction mapEntityToDomain(JpaAuditTransactionEntity source) {
        AuditTransaction domainModel = new AuditTransaction(
            source.getCorrelationId(),
            source.getRequestId(),
            source.getSenderEmail(),
            source.getSubjectLine(),
            source.getHostName(),
            source.getApplicationVersion()
        );
        
        domainModel.setOriginalSharePointUrl(source.getOriginalSharePointUrl());
        domainModel.setProcessedSharePointUrl(source.getProcessedSharePointUrl());
        domainModel.updateStatus(source.getAuditStatus(), source.getAuditEvent());
        
        if (source.getErrorCode() != null) {
            domainModel.registerFailure(
                source.getErrorCode(), 
                source.getErrorMessage(), 
                source.getAuditStatus(), 
                source.getAuditEvent()
            );
        }
        
        domainModel.setLlmPrompt(source.getLlmPrompt());
        domainModel.setLlmResponse(source.getLlmResponse());
        domainModel.setFilterJson(source.getFilterJson());
        domainModel.setRowsRead(source.getRowsRead());
        domainModel.setRowsFiltered(source.getRowsFiltered());
        domainModel.setDownloadDurationMs(source.getDownloadDurationMs());
        domainModel.setUploadDurationMs(source.getUploadDurationMs());
        domainModel.setTotalExecutionTimeMs(source.getTotalExecutionTimeMs());
        
        for (int i = 0; i < source.getRetryCount(); i++) {
            domainModel.incrementRetryCount();
        }
        
        return domainModel;
    }
}