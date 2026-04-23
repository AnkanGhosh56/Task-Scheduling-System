package com.infosys.trtservice.model;

import com.infosys.trtservice.validation.AtLeastOneNotBlank;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// This class represents the "standup_meeting" table in the database
@Entity
@Table(name = "standup_meeting")
@Data // Lombok annotation: generates getters, setters, equals, hashCode, and toString
@NoArgsConstructor // Lombok: generates a no-argument constructor
@AllArgsConstructor // Lombok: generates a constructor with all fields
// Custom validation annotation: ensures at least one of "impediments" or "actionTaken" is not blank
@AtLeastOneNotBlank(fieldNames = {"impediments", "actionTaken"},
        message = "Either impediments or actionTaken must be provided")
public class StandupMeeting {

    // Primary key column (auto-incremented ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Sprint number/name to which this standup meeting belongs
    // @NotBlank ensures sprint cannot be empty
    @NotBlank(message = "Sprint cannot be blank")
    @Column(name = "sprint_no", length = 100)
    private String sprint;

    // Column for the day of the standup (e.g., Day 1, Day 2, etc.)
    // Cannot be blank and limited to 200 characters
    @NotBlank(message = "Day cannot be blank")
    @Column(name = "day_info", length = 200)
    private String day;

    // Describes issues or obstacles team members are facing
    // Can be empty, but max 2000 characters
    @Size(max = 2000, message = "Impediments cannot exceed 2000 characters")
    @Column(length = 2000)
    private String impediments;

    // Actions taken to resolve impediments or progress updates
    // Can be empty, but max 2000 characters
    @Size(max = 2000, message = "Action taken cannot exceed 2000 characters")
    @Column(length = 2000)
    private String actionTaken;
}
