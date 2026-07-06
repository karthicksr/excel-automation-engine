package com.enterprise.platform.infrastructure.adapter.email;

import com.enterprise.platform.core.domain.model.CorrelationContext;
import com.enterprise.platform.core.domain.model.EmailMessageContext;
import com.enterprise.platform.core.ports.inbound.ProcessEmailUseCase;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.search.FlagTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.Properties;
import java.util.UUID;

/**
 * High-performance scheduled execution poller pulling messages via IMAPS over TLS (REQ-FP-001).
 * Isolates and drives transaction sequences headlessly without blocking active pipeline pools.
 */
@Component
public class ImapEmailPollerScheduler {

    private static final Logger log = LoggerFactory.getLogger(ImapEmailPollerScheduler.class);

    private final ProcessEmailUseCase pipelineOrchestrator;
    private final Properties mailProperties;

    @Value("${platform.email.imap.host}") private String imapHost;
    @Value("${platform.email.imap.port:993}") private int imapPort;
    @Value("${platform.email.imap.username}") private String imapUser;
    @Value("${platform.email.imap.password}") private String imapPassword;
    @Value("${platform.email.imap.failed-folder:Failed}") private String failedFolderName;

    public ImapEmailPollerScheduler(ProcessEmailUseCase pipelineOrchestrator) {
        this.pipelineOrchestrator = pipelineOrchestrator;
        this.mailProperties = new Properties();
        mailProperties.put("mail.store.protocol", "imaps");
        mailProperties.put("mail.imaps.ssl.enable", "true");
        mailProperties.put("mail.imaps.timeout", "15000");
        mailProperties.put("mail.imaps.connectiontimeout", "15000");
    }

    /**
     * Continuous polling daemon engine driven by centralized external configurations.
     */
    @Scheduled(cron = "${platform.scheduling.cron-expression:0 */1 * * * *}")
    public void pollMailbox() {
        log.debug("Initiating scheduled database-mailbox fetch check routine over secure IMAPS connection.");
        Session session = Session.getInstance(mailProperties);
        Store store = null;
        Folder inbox = null;

        try {
            store = session.getStore("imaps");
            store.connect(imapHost, imapPort, imapUser, imapPassword);
            inbox = store.getFolder("INBOX");
            
            // Open read-write to modify flags upon processing outcomes
            inbox.open(Folder.READ_WRITE);

            // Restrict collection strictly to UNREAD mail context items (REQ-FP-002)
            Message[] messages = inbox.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
            log.info("IMAPS scan complete. Discovered [{}] unprocessed target messages inside INBOX context.", messages.length);

            for (Message message : messages) {
                processSingleMessage(message, inbox);
            }

        } catch (MessagingException e) {
            log.error("Fatal exception interacting with remote IMAPS backend structural components.", e);
        } finally {
            closeFolder(inbox);
            closeStore(store);
            CorrelationContext.clearContext();
        }
    }

    private void processSingleMessage(Message message, Folder inbox) {
        String correlationId = UUID.randomUUID().toString();
        String requestId = UUID.randomUUID().toString();
        CorrelationContext.setContext(correlationId, requestId);

        try {
            String messageId = getMessageIdSafely(message);
            String from = InternetAddress.toString(message.getFrom());
            String subject = message.getSubject();
            String content = extractTextContent(message);

            log.info("[CID: {}] Processing message ingestion loop for ID: [{}] from address [{}]", correlationId, messageId, from);
            EmailMessageContext context = new EmailMessageContext(messageId, from, subject, content);

            // Route execution down through core inbound port pipeline boundary
            pipelineOrchestrator.process(context);

            // On success path, flip tracking flag state explicitly to SEEN (REQ-FP-003)
            message.setFlag(Flags.Flag.SEEN, true);
            log.info("[CID: {}] Message processed successfully. SEEN state flag flushed onto IMAP mail header.", correlationId);

        } catch (Exception ex) {
            log.error("[CID: {}] Execution anomaly processing active email message line item context.", correlationId, ex);
            handleProcessingFailure(message, inbox, correlationId);
        }
    }

    private void handleProcessingFailure(Message message, Folder inbox, String correlationId) {
        try {
            // Leave email unread or move to isolated directory path structure (REQ-FP-004)
            message.setFlag(Flags.Flag.SEEN, false);
            Folder failedFolder = inbox.getStore().getFolder(failedFolderName);
            
            if (failedFolder.exists()) {
                inbox.copyMessages(new Message[]{message}, failedFolder);
                message.setFlag(Flags.Flag.DELETED, true);
                inbox.expunge();
                log.warn("[CID: {}] Request processing abandoned. Message relocated safely to folder: [{}]", correlationId, failedFolderName);
            } else {
                log.warn("[CID: {}] Backup target [{}] folder missing. Leaving message isolated as UNREAD inside primary INBOX.", correlationId, failedFolderName);
            }
        } catch (MessagingException e) {
            log.error("[CID: {}] Error executing failure routing fallback policies over email systems.", correlationId, e);
        }
    }

    private String extractTextContent(Part part) throws MessagingException, IOException {
        if (part.isMimeType("text/plain")) {
            return (String) part.getContent();
        } else if (part.isMimeType("text/html")) {
            return org.jsoup.Jsoup.parse((String) part.getContent()).text();
        } else if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();
            for (int i = 0; i < multipart.getCount(); i++) {
                String result = extractTextContent(multipart.getBodyPart(i));
                if (result != null && !result.isBlank()) {
                    return result;
                }
            }
        }
        return "";
    }

    private String getMessageIdSafely(Message msg) {
        try {
            String[] headers = msg.getHeader("Message-ID");
            return (headers != null && headers.length > 0) ? headers[0] : UUID.randomUUID().toString();
        } catch (MessagingException e) {
            return UUID.randomUUID().toString();
        }
    }

    private void closeFolder(Folder folder) {
        if (folder != null && folder.isOpen()) {
            try { folder.close(true); } catch (MessagingException e) { log.error("Error closing mail folder.", e); }
        }
    }

    private void closeStore(Store store) {
        if (store != null) {
            try { store.close(); } catch (MessagingException e) { log.error("Error closing mail store link.", e); }
        }
    }
}