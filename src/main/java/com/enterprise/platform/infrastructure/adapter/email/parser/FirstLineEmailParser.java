package com.enterprise.platform.infrastructure.adapter.email.parser;

import com.enterprise.platform.core.domain.exception.BusinessValidationException;
import org.springframework.stereotype.Component;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.stream.Collectors;

/**
 * Concrete utility parsing inbound email content contracts according to REQ-EV-004.
 * Isolates the first non-empty text line as the targeted storage URL block.
 */
@Component
public class FirstLineEmailParser {

    /**
     * Parsed payload structural record encapsulating extracted tokens.
     */
    public record ParsedEmailPayload(String sharePointUrl, String instructions) {}

    /**
     * Splits an inbound raw message body into distinct target segments.
     *
     * @param rawBody Inbound multi-line email string content body.
     * @return Fully parsed and validated data transfer bundle.
     * @throws BusinessValidationException if content formatting rules are breached.
     */
    public ParsedEmailPayload parse(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            throw new BusinessValidationException("ERR_VAL_EMPTY_BODY", "Email body content is missing or completely empty.");
        }

        try (BufferedReader reader = new BufferedReader(new StringReader(rawBody.trim()))) {
            String firstLine = null;
            
            // Extract the initial non-empty string line as the primary SharePoint target locator
            while ((firstLine = reader.readLine()) != null) {
                if (!firstLine.isBlank()) {
                    break;
                }
            }

            if (firstLine == null || firstLine.isBlank()) {
                throw new BusinessValidationException("ERR_VAL_MISSING_URL", "No valid SharePoint workbook path locator line found inside email body.");
            }

            // Read all remaining content blocks as filtering commands according to REQ-EV-004
            String instructionLines = reader.lines()
                    .filter(line -> !line.isBlank())
                    .collect(Collectors.joining(" "));

            if (instructionLines.isBlank()) {
                throw new BusinessValidationException("ERR_VAL_MISSING_CRITERIA", "Email body is missing natural language column filtering instructions.");
            }

            return new ParsedEmailPayload(firstLine.trim(), instructionLines.trim());

        } catch (IOException e) {
            throw new BusinessValidationException("ERR_VAL_PARSE_FAILURE", "Failed to decode internal multi-line stream structural content.", e);
        }
    }
}