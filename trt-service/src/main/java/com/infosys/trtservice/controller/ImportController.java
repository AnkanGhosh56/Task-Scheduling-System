package com.infosys.trtservice.controller;

import com.infosys.trtservice.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/import")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @GetMapping
    public ResponseEntity<String> doImport() {
        try {
            // 1️⃣ Convert Excel → JSON (returns file path)
            String jsonFilePath = JSONConverter.convertExcelToJson();

            // 2️⃣ Import JSON → DB
            importService.importFromJsonFile(jsonFilePath);

            return ResponseEntity.ok("✅ Import completed successfully from Excel → JSON → Database");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("❌ Import failed: " + e.getMessage());
        }
    }
}
