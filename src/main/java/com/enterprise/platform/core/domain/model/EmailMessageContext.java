package com.enterprise.platform.core.domain.model;

/**
 * Immutable domain record representing an inbound email ingestion transaction context.
 */
public record EmailMessageContext(
    String messageId,
    String senderEmail,
    String subjectLine,
    String rawEmailBody
) {
    public EmailMessageContext {
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("Message-ID constraint cannot be null or blank.");
        }
        if (senderEmail == null || senderEmail.isBlank()) {
            throw new IllegalArgumentException("Sender email context parameter cannot be null.");
        }
        if (rawEmailBody == null || rawEmailBody.isBlank()) {
            throw new IllegalArgumentException("Raw email execution payload body cannot be null or empty.");
        }
    }
}