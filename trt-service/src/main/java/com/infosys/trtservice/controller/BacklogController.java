package com.infosys.trtservice.controller;


import com.infosys.trtservice.events.TaskEvent;
import com.infosys.trtservice.model.*;
import com.infosys.trtservice.repository.*;
import com.infosys.trtservice.service.TaskEventProducer;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api") // Base path for all entities
public class BacklogController {

    private final ProductBacklogRepository productRepo;
    private final SprintBacklogRepository sprintRepo;
    private final RetrospectionRepository retrosRepo;
    private final StandupRepository standupRepo;
    private final TaskEventProducer taskEventProducer;

    public BacklogController(ProductBacklogRepository productRepo,
                             SprintBacklogRepository sprintRepo,
                             RetrospectionRepository retrosRepo,
                             StandupRepository standupRepo,
                             TaskEventProducer taskEventProducer) {
        this.productRepo = productRepo;
        this.sprintRepo = sprintRepo;
        this.retrosRepo = retrosRepo;
        this.standupRepo = standupRepo;
        this.taskEventProducer = taskEventProducer;
    }

    // ------------------- PRODUCT BACKLOG -------------------

    @GetMapping("/products")
    public List<ProductBacklog> getAllProducts() {
        return productRepo.findAll();
    }

    @PostMapping("/products")
    public ResponseEntity<ProductBacklog> createProduct(@Valid @RequestBody ProductBacklog product) {
        ProductBacklog savedProduct = productRepo.save(product);

        // Publish Kafka event
        TaskEvent event = new TaskEvent(
                TaskEvent.Type.CREATED,
                savedProduct.getUsId(),
                null,
                savedProduct.getUserStoryDescription(),
                Map.of("entity", "ProductBacklog", "id", savedProduct.getId())
        );
        taskEventProducer.publishTaskEvent(event);

        return new ResponseEntity<>(savedProduct, HttpStatus.CREATED);
    }

    // ------------------- SPRINT BACKLOG -------------------

    @GetMapping("/sprints")
    public List<SprintBacklog> getAllSprints() {
        return sprintRepo.findAll();
    }

    @PostMapping("/sprints")
    public ResponseEntity<SprintBacklog> createSprint(@Valid @RequestBody SprintBacklog sprint) {
        SprintBacklog savedSprint = sprintRepo.save(sprint);

        // Publish Kafka event
        TaskEvent event = new TaskEvent(
                TaskEvent.Type.CREATED,
                savedSprint.getUsId(),
                null,
                savedSprint.getTaskDescription(),
                Map.of("entity", "SprintBacklog", "id", savedSprint.getId())
        );
        taskEventProducer.publishTaskEvent(event);

        return new ResponseEntity<>(savedSprint, HttpStatus.CREATED);
    }

    // ------------------- RETROSPECTION -------------------

    @GetMapping("/retros")
    public List<Retrospection> getAllRetros() {
        return retrosRepo.findAll();
    }

    @PostMapping("/retros")
    public ResponseEntity<Retrospection> createRetrospection(@Valid @RequestBody Retrospection retrospection) {
        Retrospection savedRetrospection = retrosRepo.save(retrospection);

        // Publish Kafka event
        TaskEvent event = new TaskEvent(
                TaskEvent.Type.CREATED,
                null,
                null,
                savedRetrospection.getStartDoing(),  // or any suitable field
                Map.of("entity", "Retrospection", "id", savedRetrospection.getId())
        );
        taskEventProducer.publishTaskEvent(event);

        return new ResponseEntity<>(savedRetrospection, HttpStatus.CREATED);
    }

    // ------------------- STANDUP MEETINGS -------------------

    @GetMapping("/standups")
    public List<StandupMeeting> getAllStandups() {
        return standupRepo.findAll();
    }

    @PostMapping("/standups")
    public ResponseEntity<StandupMeeting> createStandup(@Valid @RequestBody StandupMeeting standup) {
        StandupMeeting savedStandup = standupRepo.save(standup);

        // Publish Kafka event
        TaskEvent event = new TaskEvent(
                TaskEvent.Type.CREATED,
                null,
                null,
                savedStandup.getImpediments(),  // or any meaningful field
                Map.of("entity", "StandupMeeting", "id", savedStandup.getId())
        );
        taskEventProducer.publishTaskEvent(event);

        return new ResponseEntity<>(savedStandup, HttpStatus.CREATED);
    }
}
