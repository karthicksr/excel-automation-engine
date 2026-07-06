package com.enterprise.platform.infrastructure.adapter.email;

import com.enterprise.platform.core.ports.outbound.NotificationSenderPort;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Concrete Infrastructure Outbound Interface Adapter converting abstract notice commands
 * into rich HTML emails delivered through enterprise SMTP relays (REQ-EN-001 / REQ-EN-002).
 */
@Component
public class SmtpNotificationClient implements NotificationSenderPort {

    private static final Logger log = LoggerFactory.getLogger(SmtpNotificationClient.class);
    private final JavaMailSender mailSender;

    public SmtpNotificationClient(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendSuccessNotification(String recipientEmail, String outputAssetUrl, String correlationId) {
        log.info("[CID: {}] Dispatching processing success HTML alert notification email to target: [{}]", correlationId, recipientEmail);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(recipientEmail);
            helper.setSubject("SUCCESS: Excel Data Automation Pipeline Completed - [ID: " + correlationId + "]");
            
            String htmlContent = """
                <html>
                <body style='font-family: Calibri, Arial, sans-serif; color: #2D3748;'>
                    <h2 style='color: #1B365D;'>Excel Data Filtering Automated Pipeline Completed</h2>
                    <p>Your data slicing transformation pipeline execution completed successfully.</p>
                    <table style='border: 1px solid #E2E8F0; padding: 10px; background-color: #F7FAFC;'>
                        <tr><td><b>Transaction ID:</b></td><td>%s</td></tr>
                        <tr><td><b>Status Outcome:</b></td><td><span style='color: #2F855A; bold;'>COMPLETED</span></td></tr>
                    </table>
                    <p>The newly generated spreadsheet slice is available in SharePoint via the following secure location link:</p>
                    <p><a href='%s' style='background-color: #1B365D; color: white; padding: 8px 12px; text-decoration: none; border-radius: 4px;'>Access Output File Workbook</a></p>
                    <hr style='border: 0; border-top: 1px solid #E2E8F0; margin-top: 20px;' />
                    <p style='font-size: 11px; color: #718096;'>This notification was automatically dispatched by the Headless Automation Engine context.</p>
                </body>
                </html>
                """.formatted(correlationId, outputAssetUrl);

            helper.setText(htmlContent, true);
            mailSender.send(message);

        } catch (Exception e) {
            log.error("[CID: {}] Failed to cleanly format or route processing outcome alert message.", correlationId, e);
        }
    }

    @Override
    public void sendFailureNotification(String recipientEmail, String errorSummary, String correlationId) {
        log.warn("[CID: {}] Dispatching processing validation failure alert notification down to recipient: [{}]", correlationId, recipientEmail);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(recipientEmail);
            helper.setSubject("REJECTION: Excel Data Automation Platform Processing Fault - [ID: " + correlationId + "]");
            
            String htmlContent = """
                <html>
                <body style='font-family: Calibri, Arial, sans-serif; color: #2D3748;'>
                    <h2 style='color: #9B2C2C;'>Spreadsheet Transformation Processing Request Rejected</h2>
                    <p>The data slicing engine encountered an operational issue parsing your inbound workbook request criteria rules.</p>
                    <div style='border-left: 4px solid #9B2C2C; padding: 10px; background-color: #FFF5F5; margin: 15px 0;'>
                        <p style='margin: 0;'><b>Categorized Fault Summary:</b></p>
                        <p style='margin: 5px 0 0 0; font-family: Consolas, monospace; color: #C53030;'>%s</p>
                    </div>
                    <p>Verify that your request maps exactly to the mandatory specification: the first non-empty line contains your SharePoint path URL, and subsequent lines capture filtering expressions.</p>
                    <table style='font-size: 12px; color: #718096;'>
                        <tr><td>Transaction Context Reference Trace tracking token:</td><td>%s</td></tr>
                    </table>
                </body>
                </html>
                """.formatted(errorSummary, correlationId);

            helper.setText(htmlContent, true);
            mailSender.send(message);

        } catch (Exception e) {
            log.error("[CID: {}] Critical issue dispatching infrastructure error alert communications to root client.", correlationId, e);
        }
    }
}