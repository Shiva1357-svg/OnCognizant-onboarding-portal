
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
import org.springframework.web.multipart.MultipartFile;

import com.onboardone.model.BgvDocument;
import com.onboardone.model.DocumentStatus;
import com.onboardone.repository.BgvDocumentRepository;

@Service
public class BgvDocumentService {

    private final BgvDocumentRepository repository;

    private final Path uploadDirectory =
            Paths.get("uploads", "bgv").toAbsolutePath().normalize();

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final Set<String> ALLOWED_DOCUMENT_TYPES = Set.of(
            "Driving License",
            "PAN Card",
            "Passport",
            "Voter ID",
            "Letter of Authorization"
    );

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "jpg", "jpeg", "png");

    public BgvDocumentService(BgvDocumentRepository repository) {
        this.repository = repository;
    }

    public BgvDocument uploadDocument(
            String username,
            String documentType,
            MultipartFile file,
            String remarks) throws IOException {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Invalid candidate.");
        }

        if (!ALLOWED_DOCUMENT_TYPES.contains(documentType)) {
            throw new IllegalArgumentException("Invalid document type.");
        }

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size must not exceed 10 MB.");
        }

        String submittedName = file.getOriginalFilename();

        if (submittedName == null || submittedName.isBlank()) {
            throw new IllegalArgumentException("Invalid file name.");
        }

        String originalFileName = Paths.get(submittedName)
                .getFileName().toString();

        String extension = getExtension(originalFileName);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Only PDF, JPG, JPEG and PNG files are allowed.");
        }

        String contentType = file.getContentType();

        boolean validContentType =
                ("pdf".equals(extension) &&
                        "application/pdf".equalsIgnoreCase(contentType))
                ||
                (("jpg".equals(extension) ||
                        "jpeg".equals(extension)) &&
                        "image/jpeg".equalsIgnoreCase(contentType))
                ||
                ("png".equals(extension) &&
                        "image/png".equalsIgnoreCase(contentType));

        if (!validContentType) {
            throw new IllegalArgumentException(
                    "File type does not match the selected extension.");
        }

        Files.createDirectories(uploadDirectory);

        String storedFileName = UUID.randomUUID() + "." + extension;

        Path destination = uploadDirectory.resolve(storedFileName)
                .normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid file path.");
        }

        file.transferTo(destination);

        BgvDocument document = new BgvDocument();
        document.setUsername(username);
        document.setDocumentType(documentType);
        document.setOriginalFileName(originalFileName);
        document.setStoredFileName(storedFileName);
        document.setFilePath(destination.toString());
        document.setContentType(contentType);
        document.setRemarks(remarks);
        document.setStatus(DocumentStatus.UPLOADED);
        document.setUnavailable(false);
        document.setUploadedAt(LocalDateTime.now());

        return repository.save(document);
    }

    private String getExtension(String fileName) {

        int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            throw new IllegalArgumentException("Invalid file extension.");
        }

        return fileName.substring(dotIndex + 1)
                .toLowerCase(Locale.ROOT);
    }
    public BgvDocument markUnavailable(
            String username,
            String documentType,
            String remarks) {

        BgvDocument document = new BgvDocument();

        document.setUsername(username);
        document.setDocumentType(documentType);
        document.setRemarks(remarks);
        document.setUnavailable(true);
        document.setStatus(DocumentStatus.REQUESTED);

        return repository.save(document);
    }
}
