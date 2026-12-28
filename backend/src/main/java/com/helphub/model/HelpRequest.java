package com.helphub.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class HelpRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String requesterName;
    private String category;
    private String description;
    private String location;
    private String status = "PENDING";
    @Column(length = 10)
    private String priority = "MEDIUM";
    private String requesterEmail;
    private String managedByNgoEmail;
    private String assignedVolunteerEmail;
    private Instant createdAt;

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public void setRequesterName(String requesterName) {
        this.requesterName = requesterName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPriority() {
        return priority == null || priority.isBlank() ? "MEDIUM" : priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getRequesterEmail() {
        return requesterEmail;
    }

    public void setRequesterEmail(String requesterEmail) {
        this.requesterEmail = requesterEmail;
    }

    public String getManagedByNgoEmail() {
        return managedByNgoEmail;
    }

    public void setManagedByNgoEmail(String managedByNgoEmail) {
        this.managedByNgoEmail = managedByNgoEmail;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getAssignedVolunteerEmail() {
        return assignedVolunteerEmail;
    }

    public void setAssignedVolunteerEmail(String assignedVolunteerEmail) {
        this.assignedVolunteerEmail = assignedVolunteerEmail;
    }
}
