package com.infosys.schedularservice;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class SprintBlockMonitor {

    private static final int TIMER_START_HOUR = 7;
    private static final int TIMER_END_HOUR = 20;

    private final Map<String, int[]> sprintRowRanges = Map.of(
            "Sprint 1", new int[]{1, 26},
            "Sprint 2", new int[]{27, 53},
            "Sprint 3", new int[]{54, 79},
            "Sprint 5", new int[]{80, 105}
    );

    private final Map<String, List<String>> sprintLastValues = new HashMap<>();

    @Scheduled(fixedRate = 60000, initialDelay = 60000) // runs every minute with 1 min initial delay
    public void monitorProductBacklogSprints() {
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);

        if (hour < TIMER_START_HOUR || hour >= TIMER_END_HOUR) {
            System.out.println("TIMER PAUSED: Current time (" + hour + ":00) is outside active timer window (" +
                    TIMER_START_HOUR + ":00-" + TIMER_END_HOUR + ":00)\n");
            return;
        }

        System.out.println("\n============== Sprint Monitoring (" + new Date() + ") ==============");

        try {
            List<List<String>> sheetRows = JSONConverter.loadSheetTabAsRows("Product Backlog");

            List<String> changedSprints = new ArrayList<>();
            List<String> unchangedSprints = new ArrayList<>();

            for (Map.Entry<String, int[]> sprintEntry : sprintRowRanges.entrySet()) {
                String sprintName = sprintEntry.getKey();
                int[] range = sprintEntry.getValue();
                int startRow = range[0];
                int endRow = range[1];

                int actualStart = Math.max(startRow, 0);
                int actualEnd = Math.min(endRow, sheetRows.size() - 1);

                List<String> sprintValues = new ArrayList<>();
                for (int i = actualStart; i <= actualEnd; i++) {
                    List<String> row = sheetRows.get(i);
                    for (int col = 4; col <= 7; col++) {
                        String val = (col < row.size()) ? Optional.ofNullable(row.get(col)).orElse("") : "";
                        sprintValues.add(val);
                    }
                }

                List<String> prevValues = sprintLastValues.get(sprintName);
                if (prevValues == null) {
                    sprintLastValues.put(sprintName, new ArrayList<>(sprintValues));
                    unchangedSprints.add(sprintName + " (initialized)");
                } else if (!sprintValues.equals(prevValues)) {
                    sprintLastValues.put(sprintName, new ArrayList<>(sprintValues));
                    changedSprints.add(sprintName);
                } else {
                    unchangedSprints.add(sprintName);
                }
            }

            if (!changedSprints.isEmpty()) {
                System.out.println("\n⚡ ALERT: Changes detected in the following sprints:");
                for (String sprint : changedSprints) {
                    System.out.println("    - " + sprint);
                }

                if (!unchangedSprints.isEmpty()) {
                    System.out.println("\n⏹ No changes in:");
                    for (String sprint : unchangedSprints) {
                        System.out.println("    - " + sprint);
                    }
                }
            } else {
                System.out.println("\n⏳ No changes detected in any sprint. Skipping alert.");
            }
            System.out.println("==========================================================\n");

        } catch (Exception e) {
            System.err.println("Error during sprint monitoring: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
