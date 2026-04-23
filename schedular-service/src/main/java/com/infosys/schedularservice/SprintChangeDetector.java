package com.infosys.schedularservice;

import java.util.*;

public class SprintChangeDetector {

    private Map<String, List<List<String>>> previousSprintData = new HashMap<>();

    public void detectSprintChanges(List<List<String>> sheetRows) {
        Map<String, List<List<String>>> sprintGroups = new LinkedHashMap<>();
        String currentSprint = "Unknown Sprint";

        for (List<String> row : sheetRows) {
            String sprintA = getCellValue(row, 0);
            String sprintB = getCellValue(row, 1);

            if (containsSprint(sprintA)) currentSprint = sprintA;
            else if (containsSprint(sprintB)) currentSprint = sprintB;

            sprintGroups.computeIfAbsent(currentSprint, k -> new ArrayList<>()).add(row);
        }

        for (Map.Entry<String, List<List<String>>> entry : sprintGroups.entrySet()) {
            String sprintName = entry.getKey();
            List<List<String>> currRows = entry.getValue();
            List<List<String>> prevRows = previousSprintData.get(sprintName);

            if (prevRows == null || !compareRowsColumns(currRows, prevRows, 4, 7)) {
                System.out.println("Changes detected in " + sprintName);
                previousSprintData.put(sprintName, deepCopyRows(currRows));
            } else {
                System.out.println("No changes in " + sprintName);
            }
        }
    }

    private boolean containsSprint(String cellValue) {
        return cellValue != null && cellValue.toLowerCase().contains("sprint");
    }

    private String getCellValue(List<String> row, int index) {
        if (row == null || row.size() <= index) return "";
        return Optional.ofNullable(row.get(index)).orElse("");
    }

    private boolean compareRowsColumns(List<List<String>> rows1, List<List<String>> rows2, int colStart, int colEnd) {
        if (rows1.size() != rows2.size()) return false;

        for (int i = 0; i < rows1.size(); i++) {
            List<String> r1 = rows1.get(i);
            List<String> r2 = rows2.get(i);
            for (int c = colStart; c <= colEnd; c++) {
                String v1 = c < r1.size() ? r1.get(c) : "";
                String v2 = c < r2.size() ? r2.get(c) : "";
                if (!v1.equals(v2)) return false;
            }
        }
        return true;
    }

    private List<List<String>> deepCopyRows(List<List<String>> rows) {
        List<List<String>> copy = new ArrayList<>();
        for (List<String> row : rows) {
            copy.add(new ArrayList<>(row));
        }
        return copy;
    }
}
