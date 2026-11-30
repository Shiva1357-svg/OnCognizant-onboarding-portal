
package com.onboardone.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class CandidateAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;
    
    private LocalDate joiningDate;

    @Column(length = 150)
    private String joiningLocation;

    @Column(nullable = false)
    private String passwordHash;
    
    @Column(nullable = false, length = 150)
    private String candidateName;

    @Column(nullable = false)
    private String role = "CANDIDATE";
    
    @Column(length = 255)
    private String offerLetterFileName;

    // Candidate profile photo filename
    @Column(length = 255)
    private String photoFileName;

    private LocalDateTime createdAt = LocalDateTime.now();

    protected CandidateAccount() {
    }
    public CandidateAccount(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.candidateName = username; // temporary fallback
    }

    public String getOfferLetterFileName() {
		return offerLetterFileName;
	}

	public void setOfferLetterFileName(String offerLetterFileName) {
		this.offerLetterFileName = offerLetterFileName;
	}

	public LocalDate getJoiningDate() {
		return joiningDate;
	}

	public void setJoiningDate(LocalDate joiningDate) {
		this.joiningDate = joiningDate;
	}

	public String getJoiningLocation() {
		return joiningLocation;
	}

	public void setJoiningLocation(String joiningLocation) {
		this.joiningLocation = joiningLocation;
	}

	public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
    

    public String getCandidateName() {
		return candidateName;
	}

	public void setCandidateName(String candidateName) {
		this.candidateName = candidateName;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public void setRole(String role) {
		this.role = role;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public String getRole() {
        return role;
    }

    public String getPhotoFileName() {
        return photoFileName;
    }

    public void setPhotoFileName(String photoFileName) {
        this.photoFileName = photoFileName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
