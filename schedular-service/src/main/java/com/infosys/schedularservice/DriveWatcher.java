package com.infosys.schedularservice;

import com.infosys.schedularservice.AsyncSheetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import java.time.Instant;
@Component
public class DriveWatcher {

    private Instant lastModified = Instant.EPOCH;

    @Autowired
    private AsyncSheetService asyncSheetService;

    // Run every 1 minute
    @Scheduled(fixedRate = 60000)
    public void pollDriveForChanges() {
        try {
            Instant currentModified = Instant.now(); // Replace with actual file.getModifiedTime().toInstant()

            if (currentModified.isAfter(lastModified)) {
                System.out.println("🔄 File changed in Drive, regenerating JSON …");
                asyncSheetService.runConversionAsync("Drive change detected");
                lastModified = currentModified;
            } else {
                System.out.println("⏳ No changes detected, skipping regeneration");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
