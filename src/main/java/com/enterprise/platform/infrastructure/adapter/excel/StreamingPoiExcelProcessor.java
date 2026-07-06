package com.enterprise.platform.infrastructure.adapter.excel;

import com.enterprise.platform.core.domain.exception.BusinessValidationException;
import com.enterprise.platform.core.domain.exception.InfrastructureAdapterException;
import com.enterprise.platform.core.domain.model.FilterInstruction;
import com.enterprise.platform.core.domain.valueobject.LogicalOperator;
import com.enterprise.platform.infrastructure.adapter.excel.evaluation.RowFilterEvaluator;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler.SheetContentsHandler;
import org.apache.poi.xssf.usermodel.XSSFComment;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFRow;
import org.apache.poi.xssf.streaming.SXSSFCell;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.xml.sax.ContentHandler;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import java.io.*;
import java.nio.file.Path;
import java.util.*;

/**
 * Concrete high-performance event-driven streaming Excel parser (REQ-EX-002).
 * Utilizes SAX event pipelines to filter and slice worksheets while adhering to tight memory limits (NFR-PRF-001).
 */
@Component
public class StreamingPoiExcelProcessor {

    private static final Logger log = LoggerFactory.getLogger(StreamingPoiExcelProcessor.class);
    private final RowFilterEvaluator filterEvaluator;

    public StreamingPoiExcelProcessor(RowFilterEvaluator filterEvaluator) {
        this.filterEvaluator = filterEvaluator;
    }

    /**
     * Metrics tracker capturing sheet row processing totals.
     */
    public record ProcessingMetrics(int totalRowsRead, int totalRowsFiltered) {}

    /**
     * Parses an input spreadsheet streamingly, streams matching records to an output file, and captures run metrics.
     *
     * @param inputFilePath    Path locating the temporary source spreadsheet on disk.
     * @param outputFilePath   Target destination path for the filtered output file.
     * @param targetSheetName  Name of the specific sheet tab to process.
     * @param instructions     List containing column filter constraints.
     * @param logicalOperator  Logical operator (AND/OR) to combine filters.
     * @return ProcessingMetrics summarizing structural performance counts.
     */
    public ProcessingMetrics processFile(Path inputFilePath, Path outputFilePath, String targetSheetName, 
                                         List<FilterInstruction> instructions, LogicalOperator logicalOperator) {
        log.info("Opening Excel workbook package via low-level disk pointers: [{}]", inputFilePath.getFileName());

        // Instantiate SXSSFWorkbook with an active background disk flushing window size
        try (SXSSFWorkbook outputWorkbook = new SXSSFWorkbook(100);
             FileOutputStream fos = new FileOutputStream(outputFilePath.toFile());
             OPCPackage opcPackage = OPCPackage.open(inputFilePath.toFile(), PackageAccess.READ)) {
            
            outputWorkbook.setCompressTempFiles(true); // Enable disk compression to optimize storage usage
            SXSSFSheet targetStreamingOutputSheet = outputWorkbook.createSheet(targetSheetName);

            ReadOnlySharedStringsTable sharedStrings = new ReadOnlySharedStringsTable(opcPackage);
            XSSFReader xssfReader = new XSSFReader(opcPackage);
            XSSFReader.SheetIterator sheetIterator = (XSSFReader.SheetIterator) xssfReader.getSheetsData();
            
            InputStream targetSheetXmlStream = null;
            while (sheetIterator.hasNext()) {
                InputStream sheetStream = sheetIterator.next();
                String sheetName = sheetIterator.getSheetName();
                if (sheetName.equalsIgnoreCase(targetSheetName)) {
                    targetSheetXmlStream = sheetStream;
                    break;
                } else {
                    sheetStream.close(); // Close unneeded sheet data loops immediately
                }
            }

            if (targetSheetXmlStream == null) {
                throw new BusinessValidationException("ERR_EXCEL_SHEET_MISSING", "Target worksheet [" + targetSheetName + "] not found in workbook container.");
            }

            // Instantiate SAX handlers and inject secure structural features to mitigate XML external entity (XXE) injection vulnerabilities
            XMLReader xmlReader = XMLHelper.newXMLReader();
            xmlReader.setFeature("http://xml.org/sax/features/external-general-entities", false);
            xmlReader.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

            StreamingSheetHandler streamingContentsHandler = new StreamingSheetHandler(
                targetStreamingOutputSheet, filterEvaluator, instructions, logicalOperator
            );

            ContentHandler contentHandler = new XSSFSheetXMLHandler(
                xssfReader.getStylesTable(), null, sharedStrings, streamingContentsHandler, null, false
            );
            
            xmlReader.setContentHandler(contentHandler);
            log.info("Initiating high-throughput SAX parsing event loop over target sheet data stream.");
            xmlReader.parse(new InputSource(targetSheetXmlStream));
            targetSheetXmlStream.close();

            // Flush remaining data blocks down to disk
            outputWorkbook.write(fos);
            outputWorkbook.dispose(); // Delete temporary streaming disk files cleanly

            return new ProcessingMetrics(
                streamingContentsHandler.getReadCount(), 
                streamingContentsHandler.getFilteredWriteCount()
            );

        } catch (Exception e) {
            log.error("Fatal error during streaming Excel parsing operations.", e);
            if (e instanceof BusinessValidationException bve) throw bve;
            throw new InfrastructureAdapterException("ERR_EXCEL_ENGINE_FAULT", "The streaming Excel processor encountered an operational failure.", e);
        }
    }

    /**
     * Internal event handler processing spreadsheet cell values line by line via SAX events.
     */
    private static class StreamingSheetHandler implements SheetContentsHandler {
        private final SXSSFSheet outputSheet;
        private final RowFilterEvaluator evaluator;
        private final List<FilterInstruction> instructions;
        private final LogicalOperator logicalOperator;

        private final Map<String, Integer> headerToColumnIndexMap = new HashMap<>();
        private final Map<Integer, String> indexToHeaderMap = new HashMap<>();
        private final Map<String, String> activeRowDataBuffer = new HashMap<>();
        private final Map<Integer, String> rawIndexCellBuffer = new HashMap<>();

        private int currentOutputRowIndex = 0;
        private int readRowCount = 0;
        private int writeRowCount = 0;
        private boolean isHeaderRowProcessed = false;

        public StreamingSheetHandler(SXSSFSheet outputSheet, RowFilterEvaluator evaluator,
                                     List<FilterInstruction> instructions, LogicalOperator logicalOperator) {
            this.outputSheet = outputSheet;
            this.evaluator = evaluator;
            this.instructions = instructions;
            this.logicalOperator = logicalOperator;
        }

        @Override
        public void startRow(int rowNum) {
            activeRowDataBuffer.clear();
            rawIndexCellBuffer.clear();
        }

        @Override
        public void cell(String cellReference, String formattedValue, XSSFComment comment) {
            if (formattedValue == null) return;
            
            // Extract alphabetical column labels from coordinate cell references (e.g., "AC12" -> "AC")
            int firstDigitIdx = 0;
            while (firstDigitIdx < cellReference.length() && !Character.isDigit(cellReference.charAt(firstDigitIdx))) {
                firstDigitIdx++;
            }
            String columnLabel = cellReference.substring(0, firstDigitIdx);
            int columnIndex = transformColumnLabelToCellIndex(columnLabel);
            
            rawIndexCellBuffer.put(columnIndex, formattedValue);

            if (isHeaderRowProcessed) {
                String headerName = indexToHeaderMap.get(columnIndex);
                if (headerName != null) {
                    activeRowDataBuffer.put(headerName, formattedValue);
                }
            }
        }

        @Override
        public void endRow(int rowNum) {
            if (!isHeaderRowProcessed) {
                // Process the first discovered row as the master column header layout mapping
                for (Map.Entry<Integer, String> entry : rawIndexCellBuffer.entrySet()) {
                    String headerText = entry.getValue().trim();
                    headerToColumnIndexMap.put(headerText, entry.getKey());
                    indexToHeaderMap.put(entry.getKey(), headerText);
                }
                isHeaderRowProcessed = true;
                writeOutputRow(rawIndexCellBuffer); // Persist header columns directly onto target slice sheets
                return;
            }

            readRowCount++;
            // Evaluate current row cell attributes against filter condition constraints
            boolean isMatch = evaluator.evaluateRow(activeRowDataBuffer, instructions, logicalOperator);
            
            if (isMatch) {
                writeRowCount++;
                writeOutputRow(rawIndexCellBuffer);
            }
        }

        private void writeOutputRow(Map<Integer, String> cellData) {
            SXSSFRow newRow = outputSheet.createRow(currentOutputRowIndex++);
            for (Map.Entry<Integer, String> cellEntry : cellData.entrySet()) {
                SXSSFCell cell = newRow.createCell(cellEntry.getKey());
                cell.setCellValue(cellEntry.getValue());
            }
        }

        private int transformColumnLabelToCellIndex(String label) {
            int idx = 0;
            for (int i = 0; i < label.length(); i++) {
                idx *= 26;
                idx += (label.charAt(i) - 'A' + 1);
            }
            return idx - 1;
        }

        public int getReadCount() { return readRowCount; }
        public int getFilteredWriteCount() { return writeRowCount; }
    }
}