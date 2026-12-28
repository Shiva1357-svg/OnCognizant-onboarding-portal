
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
    
    @Column(nullable = false)
    private boolean enabled = true;

    // Candidate registration
    @Column(nullable = false)
    private boolean registrationCompleted = false;

    @Column(nullable = false)
    private boolean emailVerified = false;

    // Store only the SHA-256 hash of the registration token
    @Column(length = 64, unique = true)
    private String registrationTokenHash;

    private LocalDateTime registrationTokenExpiry;

    // Email OTP verification
    @Column(length = 64)
    private String emailVerificationCodeHash;

    private LocalDateTime emailVerificationCodeExpiry;

    // Microsoft Authenticator (TOTP)
    @Column(nullable = false)
    private boolean mfaEnabled = false;

    @Column(length = 100)
    private String totpSecret;


    @Column(length = 150)
    private String joiningLocation;
    
    @Column(nullable = false)
    private boolean mustChangePassword = false;

    @Column(nullable = true)
    private String passwordHash;
    
    @Column(nullable = false, length = 150)
    private String candidateName;

    @Column(nullable = false)
    private String role = "CANDIDATE";

    // FRESHER or EXPERIENCED; existing candidates default to EXPERIENCED.
    @Column(length = 20)
    private String candidateType = "EXPERIENCED";
    
    @Column(length = 255)
    private String offerLetterFileName;

    // Candidate profile photo filename
    @Column(length = 255)
    private String photoFileName;
    
    @Column(nullable = false)
    private boolean termsAccepted = false;

    private LocalDateTime createdAt = LocalDateTime.now();

    protected CandidateAccount() {
    }
    public CandidateAccount(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.candidateName = username; // temporary fallback
    }
    

    public boolean isEnabled() {
		return enabled;
	}
	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}
	public String getOfferLetterFileName() {
		return offerLetterFileName;
	}
    

	public boolean isTermsAccepted() {
		return termsAccepted;
	}
	public void setTermsAccepted(boolean termsAccepted) {
		this.termsAccepted = termsAccepted;
	}
	public boolean isMustChangePassword() {
		return mustChangePassword;
	}
	public void setMustChangePassword(boolean mustChangePassword) {
		this.mustChangePassword = mustChangePassword;
	}
	public boolean isRegistrationCompleted() {
		return registrationCompleted;
	}
	public void setRegistrationCompleted(boolean registrationCompleted) {
		this.registrationCompleted = registrationCompleted;
	}
	public boolean isEmailVerified() {
		return emailVerified;
	}
	public void setEmailVerified(boolean emailVerified) {
		this.emailVerified = emailVerified;
	}
	public String getRegistrationTokenHash() {
		return registrationTokenHash;
	}
	public void setRegistrationTokenHash(String registrationTokenHash) {
		this.registrationTokenHash = registrationTokenHash;
	}
	public LocalDateTime getRegistrationTokenExpiry() {
		return registrationTokenExpiry;
	}
	public void setRegistrationTokenExpiry(LocalDateTime registrationTokenExpiry) {
		this.registrationTokenExpiry = registrationTokenExpiry;
	}
	public String getEmailVerificationCodeHash() {
		return emailVerificationCodeHash;
	}
	public void setEmailVerificationCodeHash(String emailVerificationCodeHash) {
		this.emailVerificationCodeHash = emailVerificationCodeHash;
	}
	public LocalDateTime getEmailVerificationCodeExpiry() {
		return emailVerificationCodeExpiry;
	}
	public void setEmailVerificationCodeExpiry(LocalDateTime emailVerificationCodeExpiry) {
		this.emailVerificationCodeExpiry = emailVerificationCodeExpiry;
	}
	public boolean isMfaEnabled() {
		return mfaEnabled;
	}
	public void setMfaEnabled(boolean mfaEnabled) {
		this.mfaEnabled = mfaEnabled;
	}
	public String getTotpSecret() {
		return totpSecret;
	}
	public void setTotpSecret(String totpSecret) {
		this.totpSecret = totpSecret;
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

    public String getCandidateType() {
        return candidateType == null || candidateType.isBlank() ? "EXPERIENCED" : candidateType;
    }

    public void setCandidateType(String candidateType) {
        this.candidateType = candidateType;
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
