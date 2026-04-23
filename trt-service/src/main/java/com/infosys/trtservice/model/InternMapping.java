package com.infosys.trtservice.model;

import jakarta.persistence.*;

@Entity
@Table(name = "intern_mapping",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "cleanId"),
                @UniqueConstraint(columnNames = "raw")
        })
public class InternMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 400)
    private String raw;

    @Column(nullable = false, unique = true, length = 50)
    private String cleanId;

    @Column(nullable = false, length = 255)
    private String name;

    public InternMapping() {}

    public InternMapping(String raw, String cleanId, String name) {
        this.raw = raw;
        this.cleanId = cleanId;
        this.name = name;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRaw() { return raw; }
    public void setRaw(String raw) { this.raw = raw; }

    public String getCleanId() { return cleanId; }
    public void setCleanId(String cleanId) { this.cleanId = cleanId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
