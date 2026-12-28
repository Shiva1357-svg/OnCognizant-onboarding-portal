
package com.onboardone.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "offer_response",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_offer_response_username",
            columnNames = "username"
        )
    }
)
public class OfferResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    private String decision;

    private LocalDate joiningDate;

    private String contactTime;

    private String phone;

    private String workLocation;

    private LocalDateTime submittedAt;

    public OfferResponse() {
    }

    public OfferResponse(
            String username,
            String decision,
            LocalDate joiningDate,
            String contactTime,
            String phone,
            String workLocation) {

        this.username = username;
        this.decision = decision;
        this.joiningDate = joiningDate;
        this.contactTime = contactTime;
        this.phone = phone;
        this.workLocation = workLocation;
        this.submittedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getDecision() {
        return decision;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public String getContactTime() {
        return contactTime;
    }

    public String getPhone() {
        return phone;
    }

    public String getWorkLocation() {
        return workLocation;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }
}
