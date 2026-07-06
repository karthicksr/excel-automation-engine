package com.enterprise.platform.core.ports.outbound;

/**
 * Outbound alerting port handling delivery of pipeline outcomes back to consumers.
 */
public interface NotificationSenderPort {

    /**
     * Dispatches an HTML notice detailing a successful pipeline execution.
     *
     * @param recipientEmail   Target recipient address.
     * @param outputAssetUrl   Sharing pointer path referencing the new filtered workbook asset.
     * @param correlationId    Tracking key.
     */
    void sendSuccessNotification(String recipientEmail, String outputAssetUrl, String correlationId);

    /**
     * Dispatches an alert message detailing a business or infrastructure validation failure.
     *
     * @param recipientEmail Recipient address.
     * @param errorSummary   Sanitized categorical description tracking the domain failure.
     * @param correlationId  Tracking key.
     */
    void sendFailureNotification(String recipientEmail, String errorSummary, String correlationId);
}