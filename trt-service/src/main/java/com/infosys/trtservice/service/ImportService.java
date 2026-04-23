package com.infosys.trtservice.service;

import com.infosys.trtservice.model.*;
import com.infosys.trtservice.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.*;

@Service // Marks this class as a Spring Service (so Spring can detect and manage it)
public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class); // Logger for debugging and info

    // Repositories to save data into database tables
    private final ProductBacklogRepository productRepo;
    private final SprintBacklogRepository sprintRepo;
    private final StandupRepository standupRepo;
    private final RetrospectionRepository retrosRepo;
    private final Validator validator; // For validating entities before saving
    private final InternMappingRepository internMappingRepo;

    private final ObjectMapper mapper = new ObjectMapper(); // To read JSON file

    // Constructor injection for dependencies
    public ImportService(ProductBacklogRepository productRepo,
                         SprintBacklogRepository sprintRepo,
                         StandupRepository standupRepo,
                         RetrospectionRepository retrosRepo,
                         Validator validator,
                         InternMappingRepository internMappingRepo) {
        this.productRepo = productRepo;
        this.sprintRepo = sprintRepo;
        this.standupRepo = standupRepo;
        this.retrosRepo = retrosRepo;
        this.validator = validator;
        this.internMappingRepo = internMappingRepo;
    }

    // ---------- helpers ----------

    // Extract a text value from JSON by trying multiple possible keys
    private String extract(JsonNode node, String... keys) {
        if (node == null) return null;
        for (String k : keys) {
            JsonNode v = node.get(k);
            if (v != null && !v.isNull() && !v.asText().trim().isEmpty()) {
                return v.asText().trim(); // Return the first non-empty value
            }
        }
        return null; // Nothing found
    }

    // Validate an entity before saving. Return true if saved successfully
    private <T> boolean validateAndSave(T entity, org.springframework.data.jpa.repository.JpaRepository<T, Long> repo) {
        Set<ConstraintViolation<T>> violations = validator.validate(entity); // Validate fields
        if (!violations.isEmpty()) {
            // If validation fails, log warnings
            log.warn("Validation failed for {}. Violations:", entity.getClass().getSimpleName());
            violations.forEach(v -> log.warn(" - {}: {}", v.getPropertyPath(), v.getMessage()));
            return false;
        }
        repo.save(entity); // Save to database
        return true;
    }

    // Extract a Double value from JSON (handles numbers stored as string too)
    private Double extractDouble(JsonNode node, String... keys) {
        if (node == null) return null;
        for (String k : keys) {
            JsonNode v = node.get(k);
            if (v != null && !v.isNull()) {
                try {
                    if (v.isNumber()) { // If number, return directly
                        return v.asDouble();
                    } else if (v.isTextual() && !v.asText().trim().isEmpty()) {
                        // If string, try parsing as Double
                        return Double.parseDouble(v.asText().trim());
                    }
                } catch (NumberFormatException e) {
                    log.warn("Failed to parse value '{}' for key '{}' as Double. Setting to null.", v.asText(), k);
                    return null;
                }
            }
        }
        return null;
    }

    // ---------- Intern Mapping ----------

    // Normalize raw intern IDs into clean IDs
    private String normalizeUsid(String rawUsid) {
        if (rawUsid == null || rawUsid.trim().isEmpty()) return null;

        // First check if mapping already exists in database
        return internMappingRepo.findByRaw(rawUsid)
                .map(InternMapping::getCleanId)
                .orElseGet(() -> {
                    // If not found, generate a new clean ID
                    String clean = generateCleanId(rawUsid);
                    String extractedName = extractNameFromRaw(rawUsid); // Try to get name from ID string

                    // If the raw ID is just a name, skip creating mapping
                    if (rawUsid.equalsIgnoreCase(extractedName)) {
                        log.warn("Skipping intern mapping for non-standard ID: {}", rawUsid);
                        return clean;
                    }

                    // Check if cleanId already exists
                    Optional<InternMapping> existingByClean = internMappingRepo.findByCleanId(clean);
                    if (existingByClean.isPresent()) {
                        log.info("Reusing existing mapping: raw={} -> clean={}", rawUsid, clean);
                        return clean;
                    }

                    // Otherwise create new mapping and save
                    InternMapping mapping = new InternMapping();
                    mapping.setRaw(rawUsid);
                    mapping.setCleanId(clean);
                    mapping.setName(extractedName);
                    internMappingRepo.save(mapping);
                    log.info("New intern mapping inserted: {} -> {}", rawUsid, clean);
                    return clean;
                });

    }

    // Generate a clean ID by keeping only digits and prefixing with IT
    private String generateCleanId(String raw) {
        String digits = raw.replaceAll("\\D+", ""); // Remove all non-digits
        return "IT" + digits;
    }

    // Extract name from raw string if it is inside parentheses
    private String extractNameFromRaw(String raw) {
        int start = raw.indexOf("(");
        int end = raw.indexOf(")");
        if (start >= 0 && end > start) {
            return raw.substring(start + 1, end).trim();
        }
        return raw; // If no name found, return original
    }

    // ---------- import ----------

    @Transactional // Ensures all DB operations run as one transaction
    public void importFromJsonFile(String jsonFilePath) throws Exception {
        File f = new File(jsonFilePath);
        if (!f.exists()) {
            throw new IllegalArgumentException("Import JSON file not found: " + jsonFilePath);
        }

        JsonNode root = mapper.readTree(f); // Read JSON file into tree structure

        // Extract different sections of JSON
        JsonNode prodArr = root.get("Product Backlog");
        JsonNode sprintArr = root.get("Sprint Backlog");

        int productsSaved = 0;
        int sprintsSaved = 0;

        // -------- Product Backlog --------
        if (prodArr != null && prodArr.isArray()) {
            for (JsonNode pnode : prodArr) {
                String rawUsid = extract(pnode, "US ID", "us_id", "USID", "UserStoryID");
                if (rawUsid == null) continue; // Skip if no US ID

                String cleanUsid = normalizeUsid(rawUsid);

                // Create ProductBacklog entity and set fields
                ProductBacklog pb = new ProductBacklog();
                pb.setUsId(cleanUsid);
                pb.setPlannedSprint(extract(pnode, "Planned Sprint"));
                pb.setActualSprint(extract(pnode, "Actual Sprint"));
                pb.setUserStoryDescription(extract(pnode, "User Story Description"));
                pb.setMoscow(extract(pnode, "MOSCOW"));
                pb.setDependency(extract(pnode, "Dependency"));
                pb.setAssignee(extract(pnode, "Assignee"));
                pb.setStatus(extract(pnode, "Status"));

                if (validateAndSave(pb, productRepo)) {
                    productsSaved++;
                }
            }
        }

        // -------- Sprint Backlog --------
        if (sprintArr != null && sprintArr.isArray()) {
            for (JsonNode snode : sprintArr) {
                String rawUsid = extract(snode, "US ID", "UserStoryID", "us_id");
                if (rawUsid == null) continue;

                String cleanUsid = normalizeUsid(rawUsid);

                // Create SprintBacklog entity and set fields
                SprintBacklog sb = new SprintBacklog();
                sb.setUsId(cleanUsid);
                sb.setTaskId(extract(snode, "Task ID"));
                sb.setTaskDescription(extract(snode, "Task Description"));
                sb.setTaskStartDate(extract(snode, "Task Start Date", "task_start_date"));
                sb.setTaskCompletionDate(extract(snode, "Task Completion Date", "task_completion_date"));
                sb.setTeamMember(extract(snode, "Team Member"));
                sb.setStatus(extract(snode, "Status"));

                // Set activity and daily effort values
                sb.setActivity(extract(snode, "Activity"));
                sb.setOriginalEstimateEffort(extractDouble(snode, "Original Estimate Effort (In Hours)", "Original_Estimate_Effort"));
                sb.setDay1(extractDouble(snode, "Day 1"));
                sb.setDay2(extractDouble(snode, "Day 2"));
                sb.setDay3(extractDouble(snode, "Day 3"));
                sb.setDay4(extractDouble(snode, "Day 4"));
                sb.setDay5(extractDouble(snode, "Day 5"));
                sb.setDay6(extractDouble(snode, "Day 6"));
                sb.setDay7(extractDouble(snode, "Day 7"));
                sb.setDay8(extractDouble(snode, "Day 8"));
                sb.setDay9(extractDouble(snode, "Day 9"));
                sb.setDay10(extractDouble(snode, "Day 10"));
                sb.setDay11(extractDouble(snode, "Day 11"));
                sb.setDay12(extractDouble(snode, "Day 12"));
                sb.setDay13(extractDouble(snode, "Day 13"));
                sb.setDay14(extractDouble(snode, "Day 14"));

                // Link sprint backlog with corresponding product backlog if exists
                List<ProductBacklog> products = productRepo.findByUsId(cleanUsid);
                if (!products.isEmpty()) {
                    sb.setProductBacklog(products.get(0));
                }

                if (validateAndSave(sb, sprintRepo)) {
                    sprintsSaved++;
                }
            }
        }

        // -------- Standup --------
        JsonNode standArr = root.get("Stand up Meeting");
        if (standArr != null && standArr.isArray()) {
            for (JsonNode sn : standArr) {
                StandupMeeting st = new StandupMeeting();
                st.setSprint(extract(sn, "Sprint"));

                st.setDay(extract(sn, "Day"));

                st.setImpediments(extract(sn, "Impediments"));

                st.setActionTaken(extract(sn, "Action Taken"));

                validateAndSave(st, standupRepo);
            }
        }


        // -------- Retrospection --------
        JsonNode retroArr = root.get("Retrospection");
        if (retroArr != null && retroArr.isArray()) {
            for (JsonNode rn : retroArr) {
                Retrospection r = new Retrospection();

                Double srNoDouble = extractDouble(rn, "Sr_No", "Sr No", "sr_no");
                if (srNoDouble != null) {
                    r.setSrNo(srNoDouble.intValue());
                } else {
                    r.setSrNo(null);
                }

                r.setSprintNo(extract(rn, "Sprint #"));
                r.setSprintStartDate(extract(rn, "Sprint start date"));
                r.setSprintEndDate(extract(rn, "Sprint end date"));
                r.setTeamMemberName(extract(rn, "Team member name"));
                r.setStartDoing(extract(rn, "Start Doing"));
                r.setStopDoing(extract(rn, "Stop Doing"));
                r.setContinueDoing(extract(rn, "Continue Doing"));
                r.setActionTaken(extract(rn, "Action taken"));
                r.setStartOfSprint(extract(rn, "Star of Sprint"));


                validateAndSave(r, retrosRepo);
            }
        }

        log.info("✅ Import summary: productsSaved={}, sprintsSaved={}", productsSaved, sprintsSaved);
    }
}
