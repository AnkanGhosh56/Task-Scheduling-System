package com.infosys.trtservice.service;

// Import JSON handling classes from Jackson library
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

// Import Apache POI classes for reading Excel files
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.Row.MissingCellPolicy;
import org.apache.poi.ss.usermodel.DateUtil;

// Logger for printing messages
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneId;
import java.util.Date;

public class JSONConverter {

    // Logger for debugging and tracking conversion
    private static final Logger logger = LoggerFactory.getLogger(JSONConverter.class);

    /**
     * This method converts the Excel file into JSON.
     * Input: Excel file located in resources/data/Agile_Template.xlsx
     * Output: JSON file saved at target/allSheetsOutput.json
     */
    public static String convertExcelToJson() throws IOException {
        // Path of Excel file in resources
        String resourcePath = "data/Agile_Template.xlsx";

        // Path where JSON file will be saved
        Path outputPath = Paths.get(System.getProperty("user.dir"), "target", "allSheetsOutput.json");

        // Make sure the folder exists
        Files.createDirectories(outputPath.getParent());

        // Open the Excel file from resources folder
        try (InputStream fis = JSONConverter.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (fis == null) {
                throw new IllegalArgumentException("Excel file not found in resources/data/Agile_Template.xlsx");
            }

            // Create workbook from Excel input
            try (Workbook workbook = new XSSFWorkbook(fis)) {
                ObjectMapper mapper = new ObjectMapper(); // for JSON
                ObjectNode root = mapper.createObjectNode(); // root JSON object
                FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator(); // evaluate formulas

                // Loop through each sheet in Excel
                for (int s = 0; s < workbook.getNumberOfSheets(); s++) {
                    Sheet sheet = workbook.getSheetAt(s);
                    if (sheet == null) continue;

                    String sheetName = sheet.getSheetName();
                    ArrayNode sheetArray;

                    // Special handling for Sprint Backlog sheet
                    if ("Sprint Backlog".equalsIgnoreCase(sheetName)) {
                        sheetArray = convertSprintBacklogSheet(sheet, evaluator, mapper);
                    } else {
                        sheetArray = convertNormalSheet(sheet, evaluator, mapper);
                    }

                    // Add this sheet data to JSON
                    root.set(sheetName, sheetArray);
                }

                // Save JSON to file
                mapper.writerWithDefaultPrettyPrinter().writeValue(outputPath.toFile(), root);
                logger.info("✅ Conversion complete. JSON saved to: {}", outputPath.toAbsolutePath());
                return outputPath.toAbsolutePath().toString();
            }
        } catch (IOException e) {
            logger.error("❌ Error during Excel to JSON conversion", e);
            throw e;
        }
    }

    /** Convert Sprint Backlog sheet where header is row 2 and rows 3 & 4 are skipped */
    private static ArrayNode convertSprintBacklogSheet(Sheet sheet, FormulaEvaluator evaluator, ObjectMapper mapper) {
        ArrayNode sheetArray = mapper.createArrayNode();

        Row headerRow = sheet.getRow(1); // Row 2 (index 1) is header
        if (headerRow == null) return sheetArray;

        int colCount = headerRow.getLastCellNum();
        int lastRow = sheet.getLastRowNum();

        // Loop through rows starting from row 3 (skip 3 & 4)
        for (int r = 2; r <= lastRow; r++) {
            if (r == 2 || r == 3) continue; // skip these rows
            Row row = sheet.getRow(r);
            if (row == null) continue;

            ObjectNode rowObj = convertRowToJson(row, headerRow, colCount, evaluator, mapper);
            if (hasNonNullValue(rowObj)) sheetArray.add(rowObj);
        }
        return sheetArray;
    }

    /** Convert normal sheets where first row (row 1) is header */
    private static ArrayNode convertNormalSheet(Sheet sheet, FormulaEvaluator evaluator, ObjectMapper mapper) {
        ArrayNode sheetArray = mapper.createArrayNode();

        Row headerRow = sheet.getRow(0); // Row 1 (index 0) is header
        if (headerRow == null) return sheetArray;

        int colCount = headerRow.getLastCellNum();
        int lastRow = sheet.getLastRowNum();

        // Loop rows from 2nd row onward
        for (int r = 1; r <= lastRow; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            ObjectNode rowObj = convertRowToJson(row, headerRow, colCount, evaluator, mapper);
            if (hasNonNullValue(rowObj)) sheetArray.add(rowObj);
        }
        return sheetArray;
    }

    /** Convert a single row into JSON object */
    private static ObjectNode convertRowToJson(Row row, Row headerRow, int colCount,
                                               FormulaEvaluator evaluator, ObjectMapper mapper) {
        ObjectNode rowObj = mapper.createObjectNode();

        // Loop through all columns
        for (int c = 0; c < colCount; c++) {
            // Get header name from header row
            Cell headerCell = headerRow.getCell(c, MissingCellPolicy.CREATE_NULL_AS_BLANK);
            String headerName = headerCell.toString().trim();
            if (headerName.isEmpty()) headerName = "Unnamed: " + c;

            // Get cell value for this column
            Cell cell = row.getCell(c, MissingCellPolicy.CREATE_NULL_AS_BLANK);
            Object value = getCellValue(cell, evaluator);

            // Add to JSON
            if (value == null) {
                rowObj.putNull(headerName);
            } else if (value instanceof String s) {
                rowObj.put(headerName, s);
            } else if (value instanceof Double v) {
                rowObj.put(headerName, v);
            } else if (value instanceof Boolean b) {
                rowObj.put(headerName, b);
            } else {
                rowObj.put(headerName, value.toString());
            }
        }
        return rowObj;
    }

    /** Extract cell value: handles string, number, boolean, date, formula */
    private static Object getCellValue(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) return null;

        CellType type = cell.getCellType();

        // If it's a formula cell, evaluate it
        if (type == CellType.FORMULA) {
            CellValue cv = evaluator.evaluate(cell);
            if (cv == null) return null;
            return switch (cv.getCellType()) {
                case STRING -> cv.getStringValue();
                case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                        ? dateToIso(cell.getDateCellValue())
                        : cv.getNumberValue();
                case BOOLEAN -> cv.getBooleanValue();
                case BLANK -> null;
                default -> cv.formatAsString();
            };
        }

        // Handle normal cells
        return switch (type) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? dateToIso(cell.getDateCellValue())
                    : cell.getNumericCellValue();
            case BOOLEAN -> cell.getBooleanCellValue();
            case BLANK -> null;
            default -> cell.toString();
        };
    }

    /** Convert Date object into ISO 8601 string */
    private static String dateToIso(Date date) {
        if (date == null) return null;
        return date.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime().toString();
    }

    /** Check if row has at least one non-empty cell */
    private static boolean hasNonNullValue(ObjectNode node) {
        for (String fieldName : iterable(node.fieldNames())) {
            if (!node.get(fieldName).isNull()) {
                if (node.get(fieldName).isTextual() && node.get(fieldName).asText().trim().isEmpty()) {
                    continue;
                }
                return true;
            }
        }
        return false;
    }

    // Helper to loop through iterator
    private static <T> Iterable<T> iterable(final java.util.Iterator<T> it) {
        return () -> it;
    }
}
