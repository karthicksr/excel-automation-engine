package com.enterprise.platform.core.ports.outbound;

import java.io.InputStream;
import java.util.Map;

/**
 * Cloud-agnostic outbound boundary abstraction for stream-based document storage transactions.
 */
public interface DocumentStorageService {

    /**
     * Streams an asset from remote storage down to an isolated processing workspace.
     *
     * @param fileUrl       Fully resolved asset repository pointer string.
     * @param correlationId Tracking identifier mapped to the execution context.
     * @return Input stream containing the data payload.
     */
    InputStream downloadFile(String fileUrl, String correlationId);

    /**
     * Streams a processed asset back up to the target repository workspace.
     *
     * @param targetPath Target folder subdirectory path string.
     * @param fileName   Target output file name.
     * @param dataStream Stream containing the filtered asset data.
     * @param metadata   Key-value maps tracking contextual parameters.
     * @return Fully resolved string location or path pointer.
     */
    String uploadFile(String targetPath, String fileName, InputStream dataStream, Map<String, String> metadata);
}