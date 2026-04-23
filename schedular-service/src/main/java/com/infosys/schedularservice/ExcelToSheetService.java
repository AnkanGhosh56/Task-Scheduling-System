package com.infosys.schedularservice;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;

@Service
public class ExcelToSheetService {

    private String baseFileID; // make private for encapsulation

    @Autowired
    private DeleteOldSheetsService deleteOldSheetsService;

    @Async("sheetThreadExecutor")
    public CompletableFuture<String> convertExcelToSheetIfNeeded(String fileId) throws Exception {
        String taskName = "EXCEL_TO_SHEET";

        Drive driveService = new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                authorize())
                .setApplicationName("DriveToJson")
                .build();

        File originalFile = driveService.files().get(fileId).execute();

        if ("application/vnd.google-apps.spreadsheet".equals(originalFile.getMimeType())) {
            JSONConverter.logThread(taskName, "✅ File already a Google Sheet: " + originalFile.getName());
            // Set the active Sheet ID here as well in case it changed
            JSONConverter.setActiveSpreadsheetId(fileId);
            return CompletableFuture.completedFuture(fileId);
        }

        String baseName = originalFile.getName() + "_converted";
        if (AsyncSheetService.stopNextMethod) {
            deleteOldSheetsService.deleteOldConvertedSheets(baseName);
        } else {
            System.err.println("❌ Unable to delete old converted sheets ");
        }

        // Continue conversion (still Thread-2)
        File newSheet = new File();
        newSheet.setName(baseName);
        newSheet.setMimeType("application/vnd.google-apps.spreadsheet");

        File converted = driveService.files().copy(fileId, newSheet).execute();
        JSONConverter.logThread(taskName, "Excel converted to Google Sheet: " + converted.getName());

        // Set the active Spreadsheet ID here for global tracking
        JSONConverter.setActiveSpreadsheetId(converted.getId());

        setBaseFileID(converted.getId());

        return CompletableFuture.completedFuture(converted.getId());
    }


    static Credential authorize() throws Exception {
        InputStream in = ExcelToSheetService.class.getResourceAsStream("/credentials.json");
        GoogleClientSecrets secrets =
                GoogleClientSecrets.load(GsonFactory.getDefaultInstance(), new InputStreamReader(in));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                secrets,
                Collections.singleton(com.google.api.services.drive.DriveScopes.DRIVE))
                .setDataStoreFactory(new FileDataStoreFactory(Paths.get("tokens").toFile()))
                .setAccessType("offline")
                .build();

        return new AuthorizationCodeInstalledApp(flow, new LocalServerReceiver()).authorize("user");
    }

    // ---------- Getter and Setter for baseName ----------
    public String getBaseFileID() {
        return baseFileID;
    }

    public void setBaseFileID(String baseFileID) {
        this.baseFileID = this.baseFileID;
    }
}
