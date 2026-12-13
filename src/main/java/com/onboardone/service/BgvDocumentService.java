package com.onboardone.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

import com.onboardone.model.BgvDocument;
import com.onboardone.model.DocumentStatus;
import com.onboardone.repository.BgvDocumentRepository;

@Service
public class BgvDocumentService {

    private final BgvDocumentRepository repository;
    private final Path uploadDirectory;
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final Set<String> ALLOWED_DOCUMENT_TYPES = Set.of(
            "Form 16", "Form 16 - (Non-Availability of UAN number)",
            "HR Email Confirmation",
            "HR Email Confirmation - (HR Confirmation on Non-Availability of Form 16 & UAN Number)",
            "Offer/Appointment Letter", "Offer/Appointment Letter with Correct DOJ",
            "Service or Experience Letter", "UAN Number", "Marksheet",
            "Semester Marksheets", "Pay slips - Last Two Months", "10th Standard",
            "12th Standard", "Diploma", "UG", "PG", "Doctorate", "PAN Card",
            "Passport", "Aadhaar Card", "Voter ID", "Letter of Authorization");

    private static final Set<String> ALLOWED_EMPLOYER_TYPES = Set.of(
            "CURRENT", "PREVIOUS", "EDUCATION", "DATABASE", "OTHER");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");

    public BgvDocumentService(BgvDocumentRepository repository,
            @Value("${app.upload-dir:./demo-uploads}") String uploadDir) {
        this.repository = repository;
        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.uploadDirectory = uploadRoot.resolve("bgv").normalize();
    }

    public BgvDocument uploadDocument(String username, String documentType,
            MultipartFile file, String remarks) throws IOException {
        return uploadDocument(username, documentType, file, remarks, null, null, null);
    }

    public BgvDocument uploadDocument(String username, String documentType,
            MultipartFile file, String remarks, String employerType,
            String employerName, Integer employerIndex) throws IOException {

        validateCandidateAndMetadata(username, documentType, employerType, employerIndex);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file for " + documentType + ".");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(documentType + ": File size must not exceed 10 MB.");
        }

        String submittedName = file.getOriginalFilename();
        if (submittedName == null || submittedName.isBlank()) {
            throw new IllegalArgumentException("Invalid file name for " + documentType + ".");
        }
        String originalFileName = Paths.get(submittedName).getFileName().toString();
        String extension = getExtension(originalFileName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Only PDF, JPG, JPEG and PNG files are allowed.");
        }

        String contentType = file.getContentType();
        boolean validContentType = ("pdf".equals(extension) && "application/pdf".equalsIgnoreCase(contentType))
                || (("jpg".equals(extension) || "jpeg".equals(extension))
                    && "image/jpeg".equalsIgnoreCase(contentType))
                || ("png".equals(extension) && "image/png".equalsIgnoreCase(contentType));
        if (!validContentType) {
            throw new IllegalArgumentException("File type does not match the selected extension.");
        }

        Files.createDirectories(uploadDirectory);
        String storedFileName = UUID.randomUUID() + "." + extension;
        Path destination = uploadDirectory.resolve(storedFileName).normalize();
        if (!destination.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid file path.");
        }
        file.transferTo(destination);

        BgvDocument document = new BgvDocument();
        document.setUsername(username.trim());
        document.setDocumentType(documentType.trim());
        document.setEmployerType(employerType);
        document.setEmployerName(cleanEmployerName(employerName));
        document.setEmployerIndex(employerIndex);
        document.setOriginalFileName(originalFileName);
        document.setStoredFileName(storedFileName);
        document.setFilePath(destination.toString());
        document.setContentType(contentType);
        document.setRemarks(cleanRemarks(remarks));
        document.setStatus(DocumentStatus.UPLOADED);
        document.setUnavailable(false);
        document.setUploadedAt(LocalDateTime.now());
        return repository.save(document);
    }

    public BgvDocument markUnavailable(String username, String documentType, String remarks) {
        return markUnavailable(username, documentType, remarks, null, null, null);
    }

    public BgvDocument markUnavailable(String username, String documentType, String remarks,
            String employerType, String employerName, Integer employerIndex) {
        validateCandidateAndMetadata(username, documentType, employerType, employerIndex);
        String cleanReason = cleanRemarks(remarks);
        if (cleanReason == null || cleanReason.isBlank()) {
            throw new IllegalArgumentException(documentType + ": Please provide a reason in Remarks.");
        }

        BgvDocument document = new BgvDocument();
        document.setUsername(username.trim());
        document.setDocumentType(documentType.trim());
        document.setEmployerType(employerType);
        document.setEmployerName(cleanEmployerName(employerName));
        document.setEmployerIndex(employerIndex);
        document.setRemarks(cleanReason);
        document.setUnavailable(true);
        document.setStatus(DocumentStatus.REQUESTED);
        return repository.save(document);
    }

    private void validateCandidateAndMetadata(String username, String documentType,
            String employerType, Integer employerIndex) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Invalid candidate.");
        }
        if (documentType == null || !ALLOWED_DOCUMENT_TYPES.contains(documentType.trim())) {
            throw new IllegalArgumentException("Invalid document type: " + documentType);
        }
        if (employerType != null && !ALLOWED_EMPLOYER_TYPES.contains(employerType)) {
            throw new IllegalArgumentException("Invalid document category.");
        }
        if (employerIndex != null && employerIndex < 0) {
            throw new IllegalArgumentException("Invalid employer or education index.");
        }
    }

    private String cleanEmployerName(String value) {
        if (value == null || value.isBlank()) return null;
        String cleaned = value.trim();
        return cleaned.length() > 255 ? cleaned.substring(0, 255) : cleaned;
    }

    private String cleanRemarks(String value) {
        if (value == null) return null;
        String cleaned = value.trim();
        return cleaned.length() > 1000 ? cleaned.substring(0, 1000) : cleaned;
    }

    private String getExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            throw new IllegalArgumentException("Invalid file extension.");
        }
        return fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }
}
