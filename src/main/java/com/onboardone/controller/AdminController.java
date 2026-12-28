package com.onboardone.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.onboardone.model.BgvDocument;
import com.onboardone.model.BgvCandidateDetails;
import com.onboardone.model.CandidateAccount;
import com.onboardone.model.DocumentRecord;
import com.onboardone.model.DocumentStatus;
import com.onboardone.repository.BgvCandidateDetailsRepository;
import com.onboardone.repository.BgvDocumentRepository;
import com.onboardone.repository.BgvEducationDetailsRepository;
import com.onboardone.repository.CandidateAccountRepository;
import com.onboardone.repository.DocumentRecordRepository;
import com.onboardone.repository.OfferResponseRepository;
import com.onboardone.repository.OnboardingProgressRepository;

@Controller
public class AdminController {
    private final CandidateAccountRepository candidates;
    private final BgvCandidateDetailsRepository candidateDetails;
    private final BgvEducationDetailsRepository educationDetails;
    private final BgvDocumentRepository bgvDocuments;
    private final DocumentRecordRepository legacyDocuments;
    private final OfferResponseRepository offers;
    private final OnboardingProgressRepository progress;
    private final Path uploadRoot;

    public AdminController(CandidateAccountRepository candidates,
            BgvCandidateDetailsRepository candidateDetails,
            BgvEducationDetailsRepository educationDetails,
            BgvDocumentRepository bgvDocuments,
            DocumentRecordRepository legacyDocuments,
            OfferResponseRepository offers,
            OnboardingProgressRepository progress,
            @Value("${app.upload-dir:./demo-uploads}") String uploadDir) {
        this.candidates = candidates;
        this.candidateDetails = candidateDetails;
        this.educationDetails = educationDetails;
        this.bgvDocuments = bgvDocuments;
        this.legacyDocuments = legacyDocuments;
        this.offers = offers;
        this.progress = progress;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        List<CandidateAccount> allCandidates = candidates.findAll().stream()
                .filter(c -> "CANDIDATE".equalsIgnoreCase(c.getRole()))
                .toList();
        List<BgvDocument> allBgvDocuments = bgvDocuments.findAll();
        long pending = allBgvDocuments.stream()
                .filter(d -> d.getStatus() == DocumentStatus.UPLOADED
                        || d.getStatus() == DocumentStatus.UNDER_REVIEW)
                .count();
        long approved = allBgvDocuments.stream()
                .filter(d -> d.getStatus() == DocumentStatus.VERIFIED).count();
        model.addAttribute("candidates", allCandidates);
        model.addAttribute("offers", offers.findAllByOrderBySubmittedAtDesc());
        model.addAttribute("bgvDocuments", allBgvDocuments);
        model.addAttribute("totalCandidates", allCandidates.size());
        model.addAttribute("registeredCandidates", allCandidates.stream().filter(CandidateAccount::isRegistrationCompleted).count());
        model.addAttribute("pendingReviews", pending);
        model.addAttribute("approvedDocuments", approved);
        model.addAttribute("recentDocuments", allBgvDocuments.stream().limit(8).toList());
        return "admin";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard() {
        return "redirect:/admin";
    }

    @GetMapping("/admin/candidates")
    public String candidatesPage() {
        return "redirect:/admin";
    }
    @PostMapping("/admin/candidates/{id}/toggle-status")
    public String toggleCandidateStatus(
            @PathVariable Long id,
            @RequestParam boolean enabled,
            RedirectAttributes redirect) {

        CandidateAccount candidate = candidates.findById(id).orElse(null);

        if (candidate == null ||
                !"CANDIDATE".equalsIgnoreCase(candidate.getRole())) {

            redirect.addFlashAttribute(
                    "errorMessage", "Candidate was not found.");

            return "redirect:/admin";
        }

        candidate.setEnabled(enabled);
        candidates.save(candidate);

        redirect.addFlashAttribute(
                "successMessage",
                enabled
                        ? "Candidate account enabled successfully."
                        : "Candidate account disabled successfully."
        );

        return "redirect:/admin";
    }
    @GetMapping("/admin/candidates/new")
    public String createCandidatePage() {
        return "admin-create-candidate";
    }

    @GetMapping("/admin/candidates/open")
    public String openCandidate(@RequestParam String username, RedirectAttributes redirect) {
        return candidates.findByUsernameIgnoreCase(username)
                .map(c -> "redirect:/admin/candidates/" + c.getId())
                .orElseGet(() -> {
                    redirect.addFlashAttribute("errorMessage", "Candidate was not found.");
                    return "redirect:/admin";
                });
    }

    @GetMapping("/admin/candidates/{id}")
    public String candidateDetails(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        CandidateAccount candidate = candidates.findById(id).orElse(null);
        if (candidate == null || !"CANDIDATE".equalsIgnoreCase(candidate.getRole())) {
            redirect.addFlashAttribute("errorMessage", "Candidate was not found.");
            return "redirect:/admin";
        }
        String username = candidate.getUsername();
        model.addAttribute("candidate", candidate);
        model.addAttribute("details", candidateDetails.findByUsername(username).orElseGet(BgvCandidateDetails::new));
        model.addAttribute("education", educationDetails.findByUsernameOrderByYearOfPassingDesc(username));
        model.addAttribute("documents", bgvDocuments.findByUsernameOrderByCreatedAtDesc(username));
        model.addAttribute("legacyDocuments", legacyDocuments.findByUsernameOrderByUploadedAtDesc(username));
        model.addAttribute("offerResponses", offers.findByUsernameOrderBySubmittedAtDesc(username));
        return "admin-candidate-details";
    }

    @PostMapping("/admin/bgv-documents/{id}/review")
    public String reviewBgvDocument(@PathVariable Long id,
            @RequestParam String decision,
            @RequestParam(required = false) String rejectionReason,
            RedirectAttributes redirect) {
        BgvDocument document = bgvDocuments.findById(id).orElse(null);
        if (document == null) {
            redirect.addFlashAttribute("errorMessage", "Document was not found.");
            return "redirect:/admin";
        }
        if ("APPROVE".equalsIgnoreCase(decision)) {
            document.setStatus(DocumentStatus.VERIFIED);
            document.setRejectionReason(null);
            document.setVerifiedAt(LocalDateTime.now());
        } else if ("REJECT".equalsIgnoreCase(decision)) {
            if (rejectionReason == null || rejectionReason.isBlank()) {
                redirect.addFlashAttribute("errorMessage", "Please enter a reason before rejecting the document.");
                return "redirect:/admin/candidates/" + candidates.findByUsernameIgnoreCase(document.getUsername()).map(CandidateAccount::getId).orElse(-1L);
            }
            document.setStatus(DocumentStatus.REJECTED);
            document.setRejectionReason(rejectionReason.trim().substring(0, Math.min(1000, rejectionReason.trim().length())));
            document.setVerifiedAt(LocalDateTime.now());
        } else {
            redirect.addFlashAttribute("errorMessage", "Invalid review action.");
            return "redirect:/admin";
        }
        bgvDocuments.save(document);
        redirect.addFlashAttribute("successMessage", "Document review saved.");
        return candidates.findByUsernameIgnoreCase(document.getUsername())
                .map(c -> "redirect:/admin/candidates/" + c.getId()).orElse("redirect:/admin");
    }

    @GetMapping("/admin/bgv-documents/{id}/file")
    public ResponseEntity<Resource> viewBgvFile(@PathVariable Long id) throws IOException {
        BgvDocument document = bgvDocuments.findById(id).orElse(null);
        if (document == null || document.isUnavailable() || document.getStoredFileName() == null) {
            return ResponseEntity.notFound().build();
        }
        Path file = resolveBgvFile(document);
        if (file == null || !Files.isRegularFile(file)) return ResponseEntity.notFound().build();
        String contentType = document.getContentType();
        MediaType mediaType = contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
        String safeName = document.getOriginalFileName() == null ? "candidate-document" : document.getOriginalFileName().replaceAll("[\\r\\n\\\"]", "_");
        return ResponseEntity.ok().contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + safeName + "\"")
                .body(new FileSystemResource(file));
    }

    @GetMapping("/admin/legacy-documents/{id}/file")
    public ResponseEntity<Resource> viewLegacyFile(@PathVariable Long id) throws IOException {
        DocumentRecord document = legacyDocuments.findById(id).orElse(null);
        if (document == null || document.getStoredFilename() == null) return ResponseEntity.notFound().build();
        Path file = uploadRoot.resolve(document.getStoredFilename()).normalize();
        if (!file.startsWith(uploadRoot) || !Files.isRegularFile(file)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"document\"")
                .body(new FileSystemResource(file));
    }

    @PostMapping("/admin/candidates/{id}/delete")
    @Transactional
    public String deleteCandidate(@PathVariable Long id, @RequestParam String confirmation,
            RedirectAttributes redirect) {
        CandidateAccount candidate = candidates.findById(id).orElse(null);
        if (candidate == null || !"CANDIDATE".equalsIgnoreCase(candidate.getRole())) {
            redirect.addFlashAttribute("errorMessage", "Candidate was not found.");
            return "redirect:/admin";
        }
        if (!candidate.getUsername().equalsIgnoreCase(confirmation == null ? "" : confirmation.trim())) {
            redirect.addFlashAttribute("errorMessage", "Confirmation email does not match. Candidate was not deleted.");
            return "redirect:/admin/candidates/" + id;
        }
        String username = candidate.getUsername();
        try {
            for (BgvDocument document : bgvDocuments.findByUsernameOrderByCreatedAtDesc(username)) {
                Path file = resolveBgvFile(document);
                if (file != null) Files.deleteIfExists(file);
            }
            for (DocumentRecord document : legacyDocuments.findByUsernameOrderByUploadedAtDesc(username)) {
                if (document.getStoredFilename() != null) {
                    Path file = uploadRoot.resolve(document.getStoredFilename()).normalize();
                    if (file.startsWith(uploadRoot)) Files.deleteIfExists(file);
                }
            }
            if (candidate.getPhotoFileName() != null) {
                Path photo = uploadRoot.resolve("profile-photos").resolve(candidate.getPhotoFileName()).normalize();
                if (photo.startsWith(uploadRoot)) Files.deleteIfExists(photo);
            }
            if (candidate.getOfferLetterFileName() != null) {
                Path offer = uploadRoot.resolve("offer-letters").resolve(candidate.getOfferLetterFileName()).normalize();
                if (offer.startsWith(uploadRoot)) Files.deleteIfExists(offer);
            }
            bgvDocuments.deleteAll(bgvDocuments.findByUsernameOrderByCreatedAtDesc(username));
            legacyDocuments.deleteAll(legacyDocuments.findByUsernameOrderByUploadedAtDesc(username));
            offers.deleteAll(offers.findByUsernameOrderBySubmittedAtDesc(username));
            progress.deleteByUsername(username);
            candidateDetails.findByUsername(username).ifPresent(candidateDetails::delete);
            educationDetails.deleteByUsername(username);
            candidates.delete(candidate);
            redirect.addFlashAttribute("successMessage", "Candidate and associated records were deleted.");
        } catch (IOException ex) {
            redirect.addFlashAttribute("errorMessage", "Candidate files could not all be removed. No database records were deleted. Check the server logs.");
            throw new IllegalStateException("Candidate file cleanup failed for " + username, ex);
        }
        return "redirect:/admin";
    }

    private Path resolveBgvFile(BgvDocument document) {
        Path bgvRoot = uploadRoot.resolve("bgv").normalize();
        Path file;
        if (document.getFilePath() != null && !document.getFilePath().isBlank()) {
            file = Paths.get(document.getFilePath()).toAbsolutePath().normalize();
        } else if (document.getStoredFileName() != null) {
            file = bgvRoot.resolve(document.getStoredFileName()).normalize();
        } else {
            return null;
        }
        return file.startsWith(bgvRoot) ? file : null;
    }
}
