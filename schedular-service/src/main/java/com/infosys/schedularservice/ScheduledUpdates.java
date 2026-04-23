package com.infosys.schedularservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScheduledUpdates {

    @Autowired
    private AsyncSheetService asyncSheetService;

    // Daily at 12:00 PM
    @Scheduled(cron = "0 0 12 * * ?")
    public void noonUpdate() {
        asyncSheetService.runConversionAsync("Daily 12 PM");
    }

    // Daily at 06:15 PM
    @Scheduled(cron = "0 15 18 * * ?")
    public void eveningUpdate() {
        asyncSheetService.runConversionAsync("Daily 6:15 PM");
    }
}
