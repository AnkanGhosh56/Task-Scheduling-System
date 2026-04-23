package com.infosys.schedularservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import java.io.IOException;
import java.time.Instant;

@Service
public class AsyncSheetService {

    @Autowired
    private ExcelToSheetService excelToSheetService;

    private final Drive driveService;

    public AsyncSheetService(Drive driveService) {
        this.driveService = driveService;
    }

    // Fetch actual last modified time from Google Drive
    public Instant getDriveFileLastModifiedTime(String fileId) throws IOException {
        File file = driveService.files().get(fileId)
                .setFields("modifiedTime")
                .execute();
        return Instant.parse(file.getModifiedTime().toStringRfc3339());
    }

    public static volatile boolean stopNextMethod = true;

    // Full pipeline async trigger
    @Async
    public void runConversionAsync(String reason) {
        String taskName = "FULL_CONVERSION";
        JSONConverter.logThread(taskName, "Starting full conversion: " + reason);

        String fileId = null;

        try {
            fileId = JSONConverter.getFileIdFromDrive(
                    "https://docs.google.com/spreadsheets/d/1eBuewPLkkTgci-eWlqpPy3PyVPGu1emb/edit?gid=1754392808"
            );
        } catch (Exception e) {
            System.err.println("❌ Failed to fetch file ID, using backup ID: " + e.getMessage());
            fileId = "1eBuewPLkkTgci-eWlqpPy3PyVPGu1emb"; // fallback file ID
        }

        try {
            fileId = excelToSheetService.convertExcelToSheetIfNeeded(fileId).get();
        } catch (Exception e) {
            System.err.println("❌ Manual exception or conversion failed: " + e.getMessage());

            // Attempt conversion again in catch
            try {
                stopNextMethod = false;
                fileId = excelToSheetService.convertExcelToSheetIfNeeded(fileId).get();
            } catch (Exception ex) {
                System.err.println("❌ Excel to Sheet conversion still failed in catch, using existing file: " + ex.getMessage());
            }
        }

        try {
            // Set the active spreadsheet ID in JSONConverter before conversion
            JSONConverter.setActiveSpreadsheetId(fileId);

            // Convert Sheet to JSON - now only takes the output file path
            JSONConverter.convertSheetsToJson("schedular-service/src/main/resources/Output.json");
        } catch (Exception e) {
            System.err.println("❌ JSON conversion failed, skipping: " + e.getMessage());
        }

        JSONConverter.logThread(taskName, "✅ Full conversion process finished (some steps may have failed)");
    }
}
