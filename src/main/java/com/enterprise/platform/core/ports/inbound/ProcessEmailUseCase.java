package com.enterprise.platform.core.ports.inbound;

import com.enterprise.platform.core.domain.model.EmailMessageContext;

/**
 * Inbound port defining the orchestrating use-case for processing extracted ingestion requests.
 */
public interface ProcessEmailUseCase {

    /**
     * Executes the end-to-end processing pipeline for an ingested email request.
     *
     * @param emailContext Fully hydrated immutable domain context tracking metadata and instructions.
     */
    void process(EmailMessageContext emailContext);
}