package com.enterprise.platform.infrastructure.adapter.storage.compression;

import com.enterprise.platform.core.domain.exception.BusinessValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Concrete infrastructure utility enforcing compression validation policies according to REQ-SP-003.
 * Safely unpacks single-file zip archives directly into ephemeral disk targets.
 */
@Component
public class ZipStreamExtractor {

    private static final Logger log = LoggerFactory.getLogger(ZipStreamExtractor.class);
    
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("xlsx", "xls", "csv");
    private static final int BUFFER_SIZE = 4096;

    /**
     * Inspects a file stream, processes any zip packaging, and yields a direct path to the target spreadsheet.
     *
     * @param sourceStream  The raw inbound data stream from the storage layer.
     * @param isZip         Explicit flag confirming if the asset is compressed.
     * @param targetWorkDir Parent tracking workspace directory location.
     * @return Path pointing to the isolated uncompressed asset on disk.
     */
    public Path processAndExtractIfRequired(InputStream sourceStream, boolean isZip, Path targetWorkDir) {
        if (!isZip) {
            try {
                Path directFile = targetWorkDir.resolve("raw_target_workbook.xlsx");
                Files.copy(sourceStream, directFile);
                return directFile;
            } catch (IOException e) {
                throw new BusinessValidationException("ERR_STOR_DISK_WRITE_FAILED", "Failed to stage inbound binary stream directly to disk workspace.", e);
            }
        }

        log.info("Compressed file payload detected. Initiating secure archive inspection and extraction.");
        Path extractedFileTarget = null;
        int entryCount = 0;

        try (ZipInputStream zipIn = new ZipInputStream(sourceStream)) {
            ZipEntry entry;
            while ((entry = zipIn.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zipIn.closeEntry();
                    continue;
                }

                entryCount++;
                // Enforce structural rule: Maximum of one single nested item permitted (REQ-SP-003)
                if (entryCount > 1) {
                    throw new BusinessValidationException("ERR_VAL_INVALID_ZIP_ARCHIVE", "Validation structural error: Zip archive contains multiple files. Exactly one file is permitted.");
                }

                String name = entry.getName();
                log.debug("Evaluating nested archive line item target entry name: [{}]", name);
                validateExtension(name);

                // Protect against path traversal malicious injections inside entry filenames
                Path targetFile = targetWorkDir.resolve(name).normalize();
                if (!targetFile.startsWith(targetWorkDir)) {
                    throw new BusinessValidationException("ERR_SEC_PATH_TRAVERSAL_DETECTED", "Malicious nested archive extraction boundary breach path detected: " + name);
                }

                extractedFileTarget = targetFile;
                try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(targetFile.toFile()))) {
                    byte[] bytesIn = new byte[BUFFER_SIZE];
                    int read;
                    while ((read = zipIn.read(bytesIn)) != -1) {
                        bos.write(bytesIn, 0, read);
                    }
                }
                zipIn.closeEntry();
            }

            if (extractedFileTarget == null || entryCount == 0) {
                throw new BusinessValidationException("ERR_VAL_EMPTY_ZIP", "Validation structural error: The compressed zip archive contains zero valid files.");
            }

            log.info("Successfully extracted target asset from zip container workspace: [{}]", extractedFileTarget.getFileName());
            return extractedFileTarget;

        } catch (IOException e) {
            throw new BusinessValidationException("ERR_STOR_DECOMPRESSION_FAILED", "An anomaly occurred decompressing input target data archives.", e);
        }
    }

    private void validateExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot == -1) {
            throw new BusinessValidationException("ERR_VAL_UNSUPPORTED_TYPE", "The file wrapped inside the zip archive has no explicit extension type definition.");
        }
        
        String ext = fileName.substring(lastDot + 1).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessValidationException("ERR_VAL_UNSUPPORTED_TYPE", 
                "Unsupported file variant type formatted within archive content: [." + ext + "]. Only .xlsx, .xls, and .csv are supported.");
        }
    }
}