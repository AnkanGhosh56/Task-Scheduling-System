package com.infosys.trtservice.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "product_backlog", indexes = {
        @Index(name = "idx_product_usid", columnList = "us_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductBacklog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "planned_sprint", length = 200)
    private String plannedSprint;

    @Column(name = "actual_sprint", length = 200)
    private String actualSprint;

    @Column(name = "us_id", length = 100)
    private String usId;  // common key

    @Column(name = "user_story_description", length = 2000)
    private String userStoryDescription;

    @Column(length = 100)
    private String moscow;

    @Column(length = 200)
    private String dependency;

    @Column(length = 200)
    private String assignee;

    @Column(length = 200)
    private String status;

    @OneToMany(mappedBy = "productBacklog", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<SprintBacklog> sprintBacklogs = new ArrayList<>();

}
