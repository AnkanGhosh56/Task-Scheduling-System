package com.infosys.schedularservice;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.sheets.v4.Sheets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GoogleDriveConfig {

    @Bean
    public Drive drive() throws Exception {
        return new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                JSONConverter.authorize()
        ).setApplicationName("DriveToJson").build();
    }
    // Sheets service for reading Google Sheets
    @Bean
    public Sheets sheetsService() throws Exception {
        return new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                JSONConverter.authorize()
        ).setApplicationName("GoogleSheetToJsonWatcher").build();
    }

    // Drive service for accessing files and converting Excel to Sheets
    @Bean
    public Drive driveService() throws Exception {
        return new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                JSONConverter.authorize()
        ).setApplicationName("DriveService").build();
    }
}
