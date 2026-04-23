package com.infosys.schedularservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.api.services.sheets.v4.model.Spreadsheet;
import com.google.api.services.sheets.v4.model.Sheet;
import com.google.api.services.sheets.v4.model.ValueRange;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@SpringBootApplication
@EnableScheduling
@EnableAsync
@Service
public class JSONConverter {

    private static String activeSpreadsheetId;  // Central Spreadsheet ID

    public static void setActiveSpreadsheetId(String sheetId) {
        activeSpreadsheetId = sheetId;
    }

    public static String getActiveSpreadsheetId() {
        return activeSpreadsheetId;
    }

    public static void logThread(String task, String message) {
        System.out.println("[" + Thread.currentThread().getName() + " | " + task + "] " + message + " at " + LocalDateTime.now());
    }

    private static final ExecutorService parallelExecutor = Executors.newFixedThreadPool(8); // 8 threads parallel

    // ---------- Unified Google API authorization ----------

    public static Credential authorize() throws Exception {
        InputStream in = JSONConverter.class.getResourceAsStream("/credentials.json");
        GoogleClientSecrets secrets =
                GoogleClientSecrets.load(GsonFactory.getDefaultInstance(), new InputStreamReader(in));

        // Request both Sheets and Drive metadata scopes
        List<String> scopes = Arrays.asList(
                SheetsScopes.SPREADSHEETS_READONLY,
                DriveScopes.DRIVE
        );

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                secrets,
                scopes)
                .setDataStoreFactory(new FileDataStoreFactory(Paths.get("tokens").toFile()))
                .setAccessType("offline")
                .build();

        return new AuthorizationCodeInstalledApp(flow, new LocalServerReceiver()).authorize("user");
    }

    // ---------- Google Drive helper ----------

    public static String getFileIdFromDrive(String fileLink) throws Exception {
        String fileId;
        if (fileLink.contains("/d/")) {
            fileId = fileLink.split("/d/")[1].split("/")[0];
        } else if (fileLink.contains("id=")) {
            fileId = fileLink.split("id=")[1];
        } else {
            throw new IllegalArgumentException("Invalid Google Drive file link: " + fileLink);
        }

        Drive driveService = new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                authorize())
                .setApplicationName("DriveToJson")
                .build();

        File file = driveService.files().get(fileId)
                .setFields("id, name, mimeType")
                .execute();

        return file.getId();
    }

    // ---------- Parallelized Core Logic ----------

    public static void convertSheetsToJson(String jsonOutput) throws Exception {
        String spreadsheetId = getActiveSpreadsheetId();
        if (spreadsheetId == null || spreadsheetId.isEmpty()) {
            throw new IllegalStateException("Spreadsheet ID not set. Please set it before calling this method.");
        }

        Sheets service = new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                authorize())
                .setApplicationName("GoogleSheetToJson")
                .build();

        Spreadsheet spreadsheet = service.spreadsheets()
                .get(spreadsheetId)
                .setFields("sheets.properties.title")
                .execute();

        ObjectMapper mapper = new ObjectMapper();
        ObjectNode root = mapper.createObjectNode();

        List<Sheet> allSheets = spreadsheet.getSheets();

        // Process each sheet in parallel
        List<CompletableFuture<Void>> futures = allSheets.stream()
                .map(sheet -> CompletableFuture.runAsync(() -> {
                    try {
                        String sheetName = sheet.getProperties().getTitle();
                        List<List<Object>> values = service.spreadsheets().values()
                                .get(spreadsheetId, sheetName)
                                .execute()
                                .getValues();

                        if (values == null || values.isEmpty()) return;

                        ArrayNode sheetArray = "Sprint Backlog".equalsIgnoreCase(sheetName)
                                ? convertSprintBacklogSheetParallel(values, mapper)
                                : convertNormalSheetParallel(values, mapper);

                        synchronized (root) {
                            root.set(sheetName, sheetArray);
                        }

                        System.out.println(Thread.currentThread().getName() + " ✅ Completed: " + sheetName);
                    } catch (Exception e) {
                        System.err.println(e.getMessage());
                    }
                }, parallelExecutor))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        mapper.writerWithDefaultPrettyPrinter()
                .writeValue(Paths.get(jsonOutput).toFile(), root);

        System.out.println("✅ All sheets processed in parallel and saved to: " + jsonOutput);
    }

    // ---------- Row-Level Parallel Methods ----------

    private static ArrayNode convertSprintBacklogSheetParallel(List<List<Object>> values, ObjectMapper mapper) {
        ArrayNode sheetArray = mapper.createArrayNode();
        if (values.size() < 2) return sheetArray;

        List<Object> headerRow = values.get(1);

        List<CompletableFuture<ObjectNode>> rowFutures = new ArrayList<>();
        for (int r = 2; r < values.size(); r++) {
            if (r == 2 || r == 3) continue;
            final int rowIndex = r;
            rowFutures.add(CompletableFuture.supplyAsync(() -> {
                List<Object> row = values.get(rowIndex);
                ObjectNode rowObj = convertRowToJson(row, headerRow, mapper);
                return hasNonNullValue(rowObj) ? rowObj : null;
            }, parallelExecutor));
        }

        rowFutures.forEach(f -> {
            ObjectNode node = f.join();
            if (node != null) sheetArray.add(node);
        });
        return sheetArray;
    }

    private static ArrayNode convertNormalSheetParallel(List<List<Object>> values, ObjectMapper mapper) {
        ArrayNode sheetArray = mapper.createArrayNode();
        if (values.isEmpty()) return sheetArray;

        List<Object> headerRow = values.get(0);
        List<CompletableFuture<ObjectNode>> rowFutures = new ArrayList<>();

        for (int r = 1; r < values.size(); r++) {
            final int rowIndex = r;
            rowFutures.add(CompletableFuture.supplyAsync(() -> {
                List<Object> row = values.get(rowIndex);
                ObjectNode rowObj = convertRowToJson(row, headerRow, mapper);
                return hasNonNullValue(rowObj) ? rowObj : null;
            }, parallelExecutor));
        }

        rowFutures.forEach(f -> {
            ObjectNode node = f.join();
            if (node != null) sheetArray.add(node);
        });
        return sheetArray;
    }

    // ---------- Helper Methods ----------

    private static ObjectNode convertRowToJson(List<Object> row, List<Object> headerRow, ObjectMapper mapper) {
        ObjectNode rowObj = mapper.createObjectNode();
        for (int c = 0; c < headerRow.size(); c++) {
            String headerName = headerRow.get(c).toString().trim();
            if (headerName.isEmpty()) headerName = "Unnamed_" + c;
            String value = c < row.size() ? row.get(c).toString() : "";
            if (value.isEmpty()) rowObj.putNull(headerName);
            else rowObj.put(headerName, value);
        }
        return rowObj;
    }

    private static boolean hasNonNullValue(ObjectNode node) {
        var fields = node.fieldNames();
        while (fields.hasNext()) {
            var name = fields.next();
            if (!node.get(name).isNull()) {
                if (node.get(name).isTextual() && node.get(name).asText().trim().isEmpty()) continue;
                return true;
            }
        }
        return false;
    }

    // ---------- Load Sheet Tab Rows ----------
    /**
     * Load a tab (sheet) from the current active spreadsheet as a list of string rows
     * @param tabName the name of the sheet tab
     * @return list of rows with cell data as strings
     */
    public static List<List<String>> loadSheetTabAsRows(String tabName) throws Exception {
        String spreadsheetId = getActiveSpreadsheetId();
        if (spreadsheetId == null || spreadsheetId.isEmpty()) {
            throw new IllegalStateException("Spreadsheet ID not set. Please set it before calling this method.");
        }

        Sheets sheetsService = new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                authorize())
                .setApplicationName("GoogleSheetToJson")
                .build();

        ValueRange response = sheetsService.spreadsheets().values()
                .get(spreadsheetId, tabName)
                .execute();

        List<List<Object>> values = response.getValues();
        List<List<String>> outputRows = new ArrayList<>();
        if (values != null) {
            for (List<Object> row : values) {
                List<String> stringRow = new ArrayList<>();
                for (Object cell : row) {
                    stringRow.add(cell == null ? "" : cell.toString());
                }
                outputRows.add(stringRow);
            }
        }
        return outputRows;
    }
}
