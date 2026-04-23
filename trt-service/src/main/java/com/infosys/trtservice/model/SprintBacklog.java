package com.infosys.trtservice.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sprint_backlog")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SprintBacklog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "us_id", length = 100)
    private String usId;

    @Column(name = "task_id", length = 100)
    private String taskId;

    @Column(name = "task_description", length = 2000)
    private String taskDescription;

    @Column(name = "task_start_date", length = 200)
    private String taskStartDate;

    @Column(name = "task_completion_date", length = 200)
    private String taskCompletionDate;

    @Column(name = "team_member", length = 200)
    private String teamMember;

    @Column(name = "activity", length = 200)
    private String activity;

    @Column(name = "status", length = 200)
    private String status;

    @Column(name = "original_estimate_effort")
    private Double originalEstimateEffort;

    private Double day1;
    private Double day2;
    private Double day3;
    private Double day4;
    private Double day5;
    private Double day6;
    private Double day7;
    private Double day8;
    private Double day9;
    private Double day10;
    private Double day11;
    private Double day12;
    private Double day13;
    private Double day14;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_backlog_id")
    @JsonBackReference
    private ProductBacklog productBacklog;

}
