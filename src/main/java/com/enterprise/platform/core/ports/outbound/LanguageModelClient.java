package com.enterprise.platform.core.ports.outbound;

import com.enterprise.platform.core.domain.model.FilterInstruction;
import java.util.List;

/**
 * Outbound abstraction port executing structural text transformations via generative AI models.
 */
public interface LanguageModelClient {

    /**
     * Parses unstructured text into a validated list of structured filter instructions.
     *
     * @param naturalLanguageInstructions Unstructured filtering expressions from the email body.
     * @param correlationId              Tracking id for monitoring.
     * @return List containing structured filter criteria mappings.
     */
    List<FilterInstruction> parseFilterCriteria(String naturalLanguageInstructions, String correlationId);
}