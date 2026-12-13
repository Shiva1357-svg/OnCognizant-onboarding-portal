
package com.onboardone.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bgv_documents")
public class BgvDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String documentType;

    // Employment details
    @Column(length = 30)
    private String employerType;

    @Column(length = 255)
    private String employerName;

    private Integer employerIndex;

    // Uploaded file details
    private String originalFileName;

    private String storedFileName;

    private String filePath;

    private String contentType;

    // Candidate remarks
    @Column(length = 1000)
    private String remarks;

    // Admin review details
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentStatus status = DocumentStatus.REQUESTED;

    @Column(length = 1000)
    private String rejectionReason;

    private LocalDateTime verifiedAt;

    // Unavailable document flag
    @Column(nullable = false)
    private boolean unavailable = false;

    // Upload timestamps
    private LocalDateTime uploadedAt;

    private LocalDateTime createdAt;

    // Document version management
    @Column(length = 36)
    private String versionGroupId;

    @Column(nullable = false)
    private Integer versionNumber = 1;

    private Long supersedesDocumentId;

    @PrePersist
    public void onCreate() {

        this.createdAt = LocalDateTime.now();

        if (this.status == null) {
            this.status = DocumentStatus.REQUESTED;
        }

        if (this.versionGroupId == null) {
            this.versionGroupId = UUID.randomUUID().toString();
        }

        if (this.versionNumber == null) {
            this.versionNumber = 1;
        }
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getEmployerType() {
        return employerType;
    }

    public void setEmployerType(String employerType) {
        this.employerType = employerType;
    }

    public String getEmployerName() {
        return employerName;
    }

    public void setEmployerName(String employerName) {
        this.employerName = employerName;
    }

    public Integer getEmployerIndex() {
        return employerIndex;
    }

    public void setEmployerIndex(Integer employerIndex) {
        this.employerIndex = employerIndex;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getStoredFileName() {
        return storedFileName;
    }

    public void setStoredFileName(String storedFileName) {
        this.storedFileName = storedFileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    public void setStatus(DocumentStatus status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public boolean isUnavailable() {
        return unavailable;
    }

    public void setUnavailable(boolean unavailable) {
        this.unavailable = unavailable;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getVersionGroupId() {
        return versionGroupId;
    }

    public void setVersionGroupId(String versionGroupId) {
        this.versionGroupId = versionGroupId;
    }

    public Integer getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(Integer versionNumber) {
        this.versionNumber = versionNumber;
    }

    public Long getSupersedesDocumentId() {
        return supersedesDocumentId;
    }

    public void setSupersedesDocumentId(Long supersedesDocumentId) {
        this.supersedesDocumentId = supersedesDocumentId;
    }
}
