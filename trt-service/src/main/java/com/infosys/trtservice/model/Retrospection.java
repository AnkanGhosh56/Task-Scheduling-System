package com.infosys.trtservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// This entity maps to the "retrospection" table in the database
@Entity
@Table(name = "retrospection")
@Data // Lombok: generates getters, setters, toString, equals, and hashCode methods
@NoArgsConstructor // Lombok: generates a no-argument constructor
@AllArgsConstructor // Lombok: generates a constructor with all fields
public class Retrospection {

    // Primary key (auto-generated unique ID for each record)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Serial Number of the entry (to maintain ordering of rows in reports if needed)
    @Column(name = "sr_no")
    private Integer srNo;

    // Sprint number (e.g., Sprint 1, Sprint 2, etc.)
    @Column(name = "sprint_no", length = 100)
    private String sprintNo;

    // End date of the sprint
    @Column(name = "sprint_end_date", length = 200)
    private String sprintEndDate;

    // Explicit "Start of Sprint" field (could represent kickoff notes or goals)
    @Column(name = "start_of_sprint", length = 500)
    private String startOfSprint;

    // Name of the team member who gave feedback in this retrospective
    @Column(name = "team_member_name", length = 200)
    private String teamMemberName;

    // Things team members suggest to "Start Doing" from next sprint
    @Column(length = 2000)
    private String startDoing;

    // Things team members suggest to "Stop Doing" from next sprint
    @Column(length = 2000)
    private String stopDoing;

    // Things team members suggest to "Continue Doing" in future sprints
    @Column(length = 2000)
    private String continueDoing;

    // Actions actually taken based on the retrospective discussion
    @Column(length = 2000)
    private String actionTaken;

    // Start date of the sprint
    @Column(name = "sprint_start_date", length = 200)
    private String sprintStartDate;
}
