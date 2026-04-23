package com.infosys.schedularservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class SpreadsheetConfigSetter {

    @Value("${google.sheet.spreadsheetId}")
    private String spreadsheetId;

    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        System.out.println("Setting activeSpreadsheetId: " + spreadsheetId);
        JSONConverter.setActiveSpreadsheetId(spreadsheetId);
    }
}
