package com.onboardone.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class DocumentRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String username;
    private String documentType;
    private String originalFilename;
    private String storedFilename;
    private String status;
    private LocalDateTime uploadedAt;
    public DocumentRecord() {}
    public DocumentRecord(String username,String documentType,String originalFilename,String storedFilename){
        this.username=username;this.documentType=documentType;this.originalFilename=originalFilename;this.storedFilename=storedFilename;
        this.status="Uploaded – Pending Review";this.uploadedAt=LocalDateTime.now();
    }
    public Long getId(){return id;} public String getUsername(){return username;} public String getDocumentType(){return documentType;}
    public String getOriginalFilename(){return originalFilename;} public String getStoredFilename(){return storedFilename;}
    public String getStatus(){return status;} public LocalDateTime getUploadedAt(){return uploadedAt;}
    public void setStatus(String status){this.status=status;}
}
