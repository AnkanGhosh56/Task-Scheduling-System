package com.infosys.schedularservice;

import java.util.*;

public class SprintBlock {
    public String title;
    public int startRow;
    public int endRow;

    public SprintBlock(String title, int startRow, int endRow) {
        this.title = title;
        this.startRow = startRow;
        this.endRow = endRow;
    }

    // Detect all sprint blocks by "Sprint" marking in column A
    public static List<SprintBlock> detectSprints(List<List<String>> sheetRows) {
        List<SprintBlock> blocks = new ArrayList<>();
        int currentStart = -1;
        String currentTitle = null;

        for (int i = 0; i < sheetRows.size(); i++) {
            List<String> row = sheetRows.get(i);
            if (row.size() > 0 && row.get(0).toLowerCase().contains("sprint")) {
                if (currentTitle != null) {
                    blocks.add(new SprintBlock(currentTitle, currentStart, i - 1));
                }
                currentStart = i;
                currentTitle = row.get(0).trim();
            }
        }

        if (currentTitle != null) {
            blocks.add(new SprintBlock(currentTitle, currentStart, sheetRows.size() - 1));
        }

        return blocks;
    }

    // Extract columns (e.g., E-H) for rows in sprint block
    public List<List<String>> extractValues(List<List<String>> sheetRows, List<Integer> columns) {
        List<List<String>> part = new ArrayList<>();
        for (int i = startRow + 1; i <= endRow; i++) {
            if (i >= 0 && i < sheetRows.size()) {
                List<String> row = sheetRows.get(i);
                List<String> rowValues = new ArrayList<>();
                for (Integer c : columns) {
                    rowValues.add(c < row.size() ? row.get(c) : "");
                }
                part.add(rowValues);
            }
        }
        // Debug print
        System.out.println("DEBUG: Extracted values for Sprint Block [" + title + "] rows " + (startRow + 1) + " to " + endRow + ":");
        for (List<String> row : part) System.out.println(row);
        return part;
    }

    // Check if any cell changed from previous scan
    public static boolean valuesChanged(List<List<String>> before, List<List<String>> after) {
        if (before == null || after == null || before.size() != after.size()) return true;
        for (int i = 0; i < before.size(); i++) {
            List<String> bRow = before.get(i);
            List<String> aRow = after.get(i);
            if (bRow == null || aRow == null || bRow.size() != aRow.size()) return true;
            for (int j = 0; j < bRow.size(); j++) {
                String oldVal = bRow.get(j) == null ? "" : bRow.get(j).trim();
                String newVal = aRow.get(j) == null ? "" : aRow.get(j).trim();
                if (!oldVal.equals(newVal)) {
                    System.out.println("DEBUG: Value changed for Sprint, Row " + i + ", Col " + j + ": [" + oldVal + "] -> [" + newVal + "]");
                    return true;
                }
            }
        }
        return false;
    }
}
