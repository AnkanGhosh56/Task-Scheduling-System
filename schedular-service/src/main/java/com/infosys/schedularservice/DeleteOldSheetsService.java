package com.infosys.schedularservice;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeleteOldSheetsService {

    @Async("sheetThreadExecutor")
    public void deleteOldConvertedSheets(String baseName) {
        try {
            Drive driveService = new Drive.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance(),
                    ExcelToSheetService.authorize())
                    .setApplicationName("DriveToJson")
                    .build();

            // Find all previously converted files with the same name
            FileList existingFiles = driveService.files().list()
                    .setQ("name contains '" + baseName + "' and mimeType='application/vnd.google-apps.spreadsheet'")
                    .setFields("files(id, name, createdTime)")
                    .execute();

            List<File> oldFiles = existingFiles.getFiles();

            String taskName = "DELETE_OLD";

            for (File old : oldFiles) {
                try {
                    driveService.files().delete(old.getId()).execute();
                } catch (Exception e) {
                    JSONConverter.logThread(taskName, "Failed to delete old file: " + old.getName());
                }
            }

            JSONConverter.logThread(taskName, "Found " + oldFiles.size() + " old converted files and deleted ");
        } catch (Exception e) {
            JSONConverter.logThread("DELETE_OLD", "❌ Error deleting old files: " + e.getMessage());
        }
    }


}
