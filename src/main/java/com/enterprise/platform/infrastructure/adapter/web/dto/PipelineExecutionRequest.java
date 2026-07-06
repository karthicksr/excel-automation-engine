package com.enterprise.platform.infrastructure.adapter.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Technical Data Transfer Object representing an inbound REST request payload to manually trigger the pipeline.
 */
public record PipelineExecutionRequest(
    @NotBlank(message = "The target SharePoint URL is a mandatory parameter and cannot be blank.")
    @Pattern(regexp = "^https://.*", message = "The SharePoint path locator must be a secure absolute URL starting with https://")
    String sharePointUrl,

    @NotBlank(message = "Natural language instructions are mandatory to perform column slicing operations.")
    String instructions,

    @NotBlank(message = "The sender email property is required to route transaction status metrics updates.")
    @Email(message = "The provided sender email address string does not conform to standard structural formats.")
    String senderEmail
) {}