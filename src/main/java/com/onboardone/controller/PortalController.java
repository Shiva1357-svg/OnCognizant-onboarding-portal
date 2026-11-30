package com.onboardone.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.onboardone.model.CandidateAccount;
import com.onboardone.model.DocumentRecord;
import com.onboardone.model.OfferResponse;
import com.onboardone.model.OnboardingProgress;
import com.onboardone.repository.BgvDocumentRepository;
import com.onboardone.repository.CandidateAccountRepository;
import com.onboardone.repository.DocumentRecordRepository;
import com.onboardone.repository.OfferResponseRepository;
import com.onboardone.repository.OnboardingProgressRepository;
import com.onboardone.service.BgvDocumentService;

import jakarta.validation.constraints.NotBlank;

@Controller
@Validated
public class PortalController {
	private final OfferResponseRepository offerRepository;
	private final DocumentRecordRepository documentRepository;
	private final CandidateAccountRepository candidateRepository;
	private final PasswordEncoder passwordEncoder;
	private final Path uploadRoot;
	private final Path photoRoot;
	private final Path offerRoot;
	private final OnboardingProgressRepository progressRepository;
	private final BgvDocumentRepository bgvDocumentRepository;
	@Autowired
	BgvDocumentService bgvDocumentService;

	public PortalController(OfferResponseRepository offerRepository, DocumentRecordRepository documentRepository,
			BgvDocumentRepository bgvDocumentRepository, OnboardingProgressRepository progressRepository,
			CandidateAccountRepository candidateRepository, BgvDocumentService bgvDocumentService,
			PasswordEncoder passwordEncoder, @Value("${app.upload-dir:./demo-uploads}") String uploadDir)
			throws IOException {

		this.offerRepository = offerRepository;
		this.documentRepository = documentRepository;
		this.progressRepository = progressRepository;
		this.candidateRepository = candidateRepository;
		this.passwordEncoder = passwordEncoder;
		this.bgvDocumentRepository = bgvDocumentRepository;
		this.bgvDocumentService = bgvDocumentService;

		this.uploadRoot = Paths.get(uploadDir)
		        .toAbsolutePath()
		        .normalize();

		this.photoRoot = uploadRoot.resolve("profile-photos");
		this.offerRoot = uploadRoot.resolve("offer-letters");

		Files.createDirectories(uploadRoot);
		Files.createDirectories(photoRoot);
		Files.createDirectories(offerRoot);
	}



	@GetMapping("/login")
	public String login() {
		return "login";
	}

	/**
	 * Makes the logged-in candidate's profile photo filename available
	 * to all Thymeleaf pages rendered by this controller.
	 */
	@ModelAttribute("candidatePhotoFileName")
	public String candidatePhotoFileName(Authentication auth) {
		if (auth == null || !auth.isAuthenticated()
				|| "anonymousUser".equals(auth.getName())) {
			return null;
		}

		return candidateRepository.findByUsernameIgnoreCase(auth.getName())
				.map(CandidateAccount::getPhotoFileName)
				.filter(StringUtils::hasText)
				.orElse(null);
	}

	/**
	 * Supplies the actual candidate name stored by the admin,
	 * rather than displaying the login username in the header.
	 */
	@ModelAttribute("candidateDisplayName")
	public String candidateDisplayName(Authentication auth) {
		if (auth == null || !auth.isAuthenticated()
				|| "anonymousUser".equals(auth.getName())) {
			return null;
		}

		return candidateRepository.findByUsernameIgnoreCase(auth.getName())
				.map(CandidateAccount::getCandidateName)
				.filter(StringUtils::hasText)
				.orElseGet(() -> displayName(auth.getName()));
	}

	/**
	 * Serves the candidate profile photo saved by the admin upload flow.
	 */
	@GetMapping("/candidate-photos/{filename:.+}")
	@ResponseBody
	public ResponseEntity<Resource> candidatePhoto(@PathVariable String filename) throws IOException {
		if (filename == null || !filename.matches("[A-Za-z0-9._-]+")) {
			return ResponseEntity.notFound().build();
		}

		Path photoPath = photoRoot.resolve(filename).normalize();
		if (!photoPath.startsWith(photoRoot) || !Files.isRegularFile(photoPath)) {
			return ResponseEntity.notFound().build();
		}

		String detectedType = Files.probeContentType(photoPath);
		MediaType mediaType = detectedType != null
				? MediaType.parseMediaType(detectedType)
				: MediaType.APPLICATION_OCTET_STREAM;

		return ResponseEntity.ok()
				.contentType(mediaType)
				.header("Content-Disposition", "inline; filename=\"" + filename + "\"")
				.body(new FileSystemResource(photoPath));
	}

	@GetMapping("/dashboard")
	public String dashboard(Authentication auth, Model model) {
		model.addAttribute("candidateName", displayName(auth.getName()));
		CandidateAccount candidate = candidateRepository
		        .findByUsernameIgnoreCase(auth.getName())
		        .orElse(null);

		model.addAttribute("joiningDate",
		        candidate != null ? candidate.getJoiningDate() : null);
		model.addAttribute("offer",
				offerRepository.findByUsernameOrderBySubmittedAtDesc(auth.getName()).stream().findFirst().orElse(null));
		model.addAttribute("documents", documentRepository.findByUsernameOrderByUploadedAtDesc(auth.getName()));
		model.addAttribute("offerStatus", getSectionStatus(auth.getName(), "OFFER"));

		model.addAttribute("bgvStatus", getSectionStatus(auth.getName(), "BGV"));

		model.addAttribute("prejoiningStatus", getSectionStatus(auth.getName(), "PREJOINING"));

		model.addAttribute("day1Status", getSectionStatus(auth.getName(), "DAY1"));
		return "dashboard";
	}
   
	@GetMapping("/debug-auth")
	@ResponseBody
	public String debugAuth(Authentication authentication) {
	    return "Username: " + authentication.getName()
	            + "\nAuthorities: " + authentication.getAuthorities();
	}
	@GetMapping("/offer")
	public String offer(Authentication auth, Model model) {
       
	    String username = auth.getName();
	    System.out.println("========== OFFER DEBUG ==========");
	    System.out.println("Logged-in username: " + username);
	  

	    CandidateAccount candidate = candidateRepository
	            .findByUsernameIgnoreCase(username)
	            .orElse(null);
	    System.out.println("Candidate found: " + (candidate != null));
	    model.addAttribute("candidateName",
	            candidate != null && candidate.getCandidateName() != null
	                    ? candidate.getCandidateName()
	                    : displayName(username));

	    model.addAttribute("joiningDate",
	            candidate != null ? candidate.getJoiningDate() : null);

	    model.addAttribute("location",
	            candidate != null ? candidate.getJoiningLocation() : null);

	    model.addAttribute("hasOfferLetter",
	            candidate != null
	                    && candidate.getOfferLetterFileName() != null);

	    model.addAttribute("offer",
	            offerRepository.findByUsernameOrderBySubmittedAtDesc(username)
	                    .stream().findFirst().orElse(null));

	    markInProgress(username, "OFFER");

System.out.println("=================================");

	    return "offer";
	    
	}

	@GetMapping("/candidate/offer-letter")
	public ResponseEntity<Resource> downloadOfferLetter(Authentication auth)
	        throws IOException {

	    CandidateAccount candidate = candidateRepository
	            .findByUsernameIgnoreCase(auth.getName())
	            .orElse(null);

	    if (candidate == null
	            || candidate.getOfferLetterFileName() == null) {
	        return ResponseEntity.notFound().build();
	    }

	    Path filePath = offerRoot
	            .resolve(candidate.getOfferLetterFileName())
	            .normalize();

	    if (!filePath.startsWith(offerRoot)
	            || !Files.isRegularFile(filePath)) {
	        return ResponseEntity.notFound().build();
	    }

	    Resource resource = new FileSystemResource(filePath);

	    return ResponseEntity.ok()
	    		.contentType(org.springframework.http.MediaType.parseMediaType("application/pdf"))
	            .header("Content-Disposition","inline; filename=\"Offer-Letter.pdf\"")
	            .body(resource);
	}
	@PostMapping("/offer/respond")
	public String respond(@RequestParam String decision, @RequestParam(required = false) String joiningDate,
			@RequestParam(required = false) String contactTime, @RequestParam(required = false) String phone,
			@RequestParam(required = false) String location, Authentication auth, RedirectAttributes redirect) {

		if (!decision.equals("Accept Offer") && !decision.equals("Decline Offer")) {

			redirect.addFlashAttribute("errorMessage", "Please select Accept Offer or Decline Offer.");

			return "redirect:/offer";
		}

		// DECLINE OFFER
		if ("Decline Offer".equals(decision)) {

			offerRepository.save(new OfferResponse(auth.getName(), decision, null, null, null, null));

			redirect.addFlashAttribute("successMessage", "Your offer response has been submitted.");

			return "redirect:/offer";
		}

		// ACCEPT OFFER VALIDATION
		if (joiningDate == null || joiningDate.isBlank() || contactTime == null || contactTime.isBlank()
				|| phone == null || !phone.matches("[0-9+()\\- ]{7,20}") || location == null || location.isBlank()) {

			redirect.addFlashAttribute("errorMessage", "Please provide all required joining details.");

			return "redirect:/offer";
		}

		// SAVE ACCEPTANCE
		offerRepository.save(new OfferResponse(auth.getName(), decision, LocalDate.parse(joiningDate), contactTime,
				phone, location));

		markCompleted(auth.getName(), "OFFER");

		redirect.addFlashAttribute("successMessage", "Your offer has been successfully accepted.");

		// Navigate to Background Verification page
		return "redirect:/bgv-overview";
	}

	@PostMapping("/recruiter")
	public String recruiter(@RequestParam @NotBlank String message, Authentication auth, RedirectAttributes redirect) {
		redirect.addFlashAttribute("successMessage",
				"Your demo recruiter query has been recorded for " + displayName(auth.getName()) + ".");
		return "redirect:/offer";
	}

	@GetMapping("/bgv")
	public String bgv(Authentication auth, Model model) {
		model.addAttribute("candidateName", displayName(auth.getName()));
		CandidateAccount candidate = candidateRepository
		        .findByUsernameIgnoreCase(auth.getName())
		        .orElse(null);

		model.addAttribute("joiningDate",
		        candidate != null ? candidate.getJoiningDate() : null);
		return "bgv-overview";
	}

	@PostMapping("/bgv/upload")
	public String uploadBgvDocuments(MultipartHttpServletRequest request,
			@RequestParam(value = "unavailableDocs", required = false) List<String> unavailableDocs,
			Authentication auth, RedirectAttributes redirect) {

		String username = auth.getName();

		Map<String, String> documentFields = new LinkedHashMap<>();

		documentFields.put("Driving License", "DrivingLicense");
		documentFields.put("PAN Card", "PANCard");
		documentFields.put("Passport", "Passport");
		documentFields.put("Voter ID", "VoterID");
		documentFields.put("Letter of Authorization", "LetterOfAuthorization");

		Set<String> unavailable = unavailableDocs == null ? Collections.emptySet() : new HashSet<>(unavailableDocs);

		try {

			// Validate all document rows before processing.
			for (Map.Entry<String, String> entry : documentFields.entrySet()) {

				String documentType = entry.getKey();
				String fieldName = "files_" + entry.getValue();

				List<MultipartFile> uploadedFiles = request.getFiles(fieldName);

				boolean hasFile = uploadedFiles.stream().anyMatch(file -> !file.isEmpty());

				boolean isUnavailable = unavailable.contains(documentType);

				if (hasFile && isUnavailable) {
					throw new IllegalArgumentException(documentType + ": Upload a file or mark unavailable, not both.");
				}

				if (!hasFile && !isUnavailable) {
					throw new IllegalArgumentException(
							documentType + ": Please upload the document or mark it unavailable.");
				}
			}

			// Process documents.
			for (Map.Entry<String, String> entry : documentFields.entrySet()) {

				String documentType = entry.getKey();
				String suffix = entry.getValue();

				String fieldName = "files_" + suffix;
				String remarks = request.getParameter("remarks_" + suffix);

				List<MultipartFile> uploadedFiles = request.getFiles(fieldName);

				boolean hasFile = uploadedFiles.stream().anyMatch(file -> !file.isEmpty());

				if (hasFile) {

					// Supports multiple Passport files.
					for (MultipartFile file : uploadedFiles) {
						if (!file.isEmpty()) {
							bgvDocumentService.uploadDocument(username, documentType, file, remarks);
						}
					}

				} else if (unavailable.contains(documentType)) {

					bgvDocumentService.markUnavailable(username, documentType, remarks);
				}
			}

			redirect.addFlashAttribute("successMessage", "BGV documents submitted successfully.");

		} catch (IllegalArgumentException | IOException e) {

			redirect.addFlashAttribute("errorMessage", e.getMessage());
		}

		return "redirect:/bgv/documents";
	}

	@GetMapping("/bgv-overview")
	public String bgvOverview(Authentication auth, Model model) {

		model.addAttribute("candidateName", displayName(auth.getName()));

		CandidateAccount candidate = candidateRepository
		        .findByUsernameIgnoreCase(auth.getName())
		        .orElse(null);

		model.addAttribute("joiningDate",
		        candidate != null ? candidate.getJoiningDate() : null);

		model.addAttribute("location", "Bengaluru");

		return "bgv-overview";
	}
	
	@GetMapping("/")
	public String root() {
	    return "redirect:/oauth2/authorization/microsoft";
	}

	@PostMapping("/bgv/upload-old")
	public String upload(@RequestParam String documentType, @RequestParam("file") MultipartFile file,
			Authentication auth, RedirectAttributes redirect) {
		if (file.isEmpty()) {
			redirect.addFlashAttribute("errorMessage", "Choose a file before uploading.");
			return "redirect:/bgv";
		}
		if (file.getSize() > 5 * 1024 * 1024) {
			redirect.addFlashAttribute("errorMessage", "Maximum file size is 5 MB.");
			return "redirect:/bgv";
		}
		String original = StringUtils
				.cleanPath(file.getOriginalFilename() == null ? "document" : file.getOriginalFilename());
		String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
		if (!java.util.Set.of("pdf", "png", "jpg", "jpeg").contains(ext)) {
			redirect.addFlashAttribute("errorMessage", "Only PDF, JPG and PNG demo files are allowed.");
			return "redirect:/bgv";
		}
		String stored = UUID.randomUUID() + "." + ext;
		try {
			Path destination = uploadRoot.resolve(stored).normalize();
			if (!destination.startsWith(uploadRoot))
				throw new IOException("Invalid upload path");
			Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
			documentRepository.save(new DocumentRecord(auth.getName(), documentType, original, stored));
			redirect.addFlashAttribute("successMessage",
					"Demo document uploaded successfully. It is pending admin review.");
		} catch (IOException ex) {
			redirect.addFlashAttribute("errorMessage", "Upload failed. Please try again.");
		}
		markCompleted(auth.getName(), "BGV");
		return "redirect:/bgv";
	}

	@GetMapping("/prejoining")
	public String prejoining(Authentication auth, Model model) {
		model.addAttribute("candidateName", displayName(auth.getName()));
		model.addAttribute("latestOffer",
				offerRepository.findByUsernameOrderBySubmittedAtDesc(auth.getName()).stream().findFirst().orElse(null));
		model.addAttribute("submitted", false);
		markInProgress(auth.getName(), "PREJOINING");
		return "prejoining";
	}

	@PostMapping("/prejoining/complete")
	public String completePrejoining(Authentication auth, RedirectAttributes redirect) {
		markCompleted(auth.getName(), "PREJOINING");
		redirect.addFlashAttribute("successMessage", "Your demo pre-joining details have been marked as submitted.");

		return "redirect:/prejoining?completed";
	}

	@GetMapping("/admin")
	public String admin(Model model) {
		model.addAttribute("candidates", candidateRepository.findAll());
		model.addAttribute("offers", offerRepository.findAllByOrderBySubmittedAtDesc());
		model.addAttribute("documents", documentRepository.findAllByOrderByUploadedAtDesc());
		return "admin";
	}

	@PostMapping("/admin/candidates/new")
	public String createCandidate(@RequestParam String candidateName,
	        @RequestParam String username,
	        @RequestParam String password,
	        @RequestParam("profilePhoto") MultipartFile profilePhoto,
	        @RequestParam("offerLetter") MultipartFile offerLetter,
	        @RequestParam LocalDate joiningDate,
	        @RequestParam String joiningLocation,
	        RedirectAttributes redirect){

		String cleanUser = username.trim().toLowerCase();
		// Validate offer letter
		if (offerLetter == null || offerLetter.isEmpty()) {
		    redirect.addFlashAttribute("errorMessage",
		            "Please upload the offer letter.");
		    return "redirect:/admin/candidates/new";
		}

		if (offerLetter.getSize() > 10 * 1024 * 1024) {
		    redirect.addFlashAttribute("errorMessage",
		            "Offer letter must not exceed 10 MB.");
		    return "redirect:/admin/candidates/new";
		}

		String offerOriginalName = offerLetter.getOriginalFilename();

		String offerExtension = (offerOriginalName != null
		        && offerOriginalName.contains("."))
		        ? offerOriginalName.substring(
		                offerOriginalName.lastIndexOf('.') + 1).toLowerCase()
		        : "";

		if (!"pdf".equals(offerExtension)
		        || !"application/pdf".equalsIgnoreCase(offerLetter.getContentType())) {
		    redirect.addFlashAttribute("errorMessage",
		            "Only PDF offer letters are allowed.");
		    return "redirect:/admin/candidates/new";
		}
		if (!cleanUser.matches("[a-z0-9._@-]{4,80}")) {
			redirect.addFlashAttribute("errorMessage", "Use a valid username (4–80 characters).");
			return "redirect:/admin/candidates/new";
		}

		if (password == null || password.length() < 10) {
			redirect.addFlashAttribute("errorMessage", "Temporary password must contain at least 10 characters.");
			return "redirect:/admin/candidates/new";
		}

		if (cleanUser.equals("admin") || candidateRepository.existsByUsernameIgnoreCase(cleanUser)) {
			redirect.addFlashAttribute("errorMessage", "That username already exists.");
			return "redirect:/admin/candidates/new";
		}

		// Validate candidate photo
		if (profilePhoto == null || profilePhoto.isEmpty()) {
			redirect.addFlashAttribute("errorMessage", "Please upload a candidate profile photo.");
			return "redirect:/admin/candidates/new";
		}

		if (profilePhoto.getSize() > 2 * 1024 * 1024) {
			redirect.addFlashAttribute("errorMessage", "Profile photo must not exceed 2 MB.");
			return "redirect:/admin/candidates/new";
		}
		if (candidateName == null || candidateName.isBlank()
		        || candidateName.trim().length() > 150) {
		    redirect.addFlashAttribute("errorMessage",
		            "Please enter a valid candidate name.");
		    return "redirect:/admin/candidates/new";
		}

		String originalName = profilePhoto.getOriginalFilename();

		String extension = (originalName != null && originalName.contains("."))
				? originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase()
				: "";

		if (!java.util.Set.of("jpg", "jpeg", "png").contains(extension)) {
			redirect.addFlashAttribute("errorMessage", "Only JPG, JPEG and PNG profile photos are allowed.");
			return "redirect:/admin/candidates/new";
		}

		String photoFileName = UUID.randomUUID() + "." + extension;

		try {
			Path destination = photoRoot.resolve(photoFileName).normalize();

			if (!destination.startsWith(photoRoot)) {
				throw new IOException("Invalid photo path");
			}
			String offerFileName = UUID.randomUUID() + ".pdf";

			Path offerDestination = offerRoot.resolve(offerFileName).normalize();

			if (!offerDestination.startsWith(offerRoot)) {
			    throw new IOException("Invalid offer letter path");
			}

			Files.copy(offerLetter.getInputStream(), offerDestination,
			        StandardCopyOption.REPLACE_EXISTING);
			Files.copy(profilePhoto.getInputStream(), destination,
			        StandardCopyOption.REPLACE_EXISTING);

			CandidateAccount candidate =
			        new CandidateAccount(cleanUser, passwordEncoder.encode(password));

			candidate.setPhotoFileName(photoFileName);
			candidate.setCandidateName(candidateName.trim());
			candidate.setOfferLetterFileName(offerFileName);
			candidate.setJoiningDate(joiningDate);
			candidate.setJoiningLocation(joiningLocation.trim());
			
			candidateRepository.save(candidate);

			redirect.addFlashAttribute("successMessage", "Candidate account and profile photo created successfully.");

		} catch (IOException ex) {
			redirect.addFlashAttribute("errorMessage", "Profile photo upload failed. Please try again.");
		}

		return "redirect:/admin/candidates/new";
	}

	@GetMapping("/admin/dashboard")
	public String adminDashboard() {
		return "admin-dashboard";
	}

	@GetMapping("/admin/candidates")
	public String viewCandidates() {
		return "admin-candidates";
	}
	@GetMapping("/admin/candidates/new")
	public String createCandidate() {
	    return "admin-create-candidate";
	}

	@PostMapping("/admin/documents/{id}/status")
	public String updateDocumentStatus(@PathVariable Long id, @RequestParam String status,
			RedirectAttributes redirect) {
		if (!java.util.Set.of("Approved", "Rejected", "Needs More Information").contains(status)) {
			redirect.addFlashAttribute("errorMessage", "Invalid document status.");
			return "redirect:/admin";
		}
		documentRepository.findById(id).ifPresent(doc -> doc.setStatus(status));
		documentRepository.findById(id).ifPresent(documentRepository::save);
		redirect.addFlashAttribute("successMessage", "Document review status updated.");
		return "redirect:/admin";
	}

	private String displayName(String username) {
		if (username.equalsIgnoreCase("candidate"))
			return "Demo Candidate";
		String cleaned = username.replaceAll("[._@-]", " ");
		StringBuilder result = new StringBuilder();
		for (String part : cleaned.split("\\s+")) {
			if (!part.isBlank())
				result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
		}
		return result.toString().trim();
	}

	private void markInProgress(String username, String section) {

		OnboardingProgress progress = progressRepository.findByUsernameAndSection(username, section)
				.orElseGet(() -> new OnboardingProgress(username, section, "Yet to Start"));

		// Never downgrade a completed section
		if (!"Completed".equals(progress.getStatus())) {
			progress.setStatus("InProgress");
			progressRepository.save(progress);
		}
	}

	private void markCompleted(String username, String section) {

		OnboardingProgress progress = progressRepository.findByUsernameAndSection(username, section)
				.orElseGet(() -> new OnboardingProgress(username, section, "Yet to Start"));

		progress.setStatus("Completed");
		progressRepository.save(progress);
	}

	private String getSectionStatus(String username, String section) {

		return progressRepository.findByUsernameAndSection(username, section).map(OnboardingProgress::getStatus)
				.orElse("Yet to Start");
	}

	@GetMapping("/bgv/documents")
	public String bgvDocuments(Authentication auth, Model model) {

		String username = auth.getName();

		model.addAttribute("candidateName", displayName(username));

		model.addAttribute("documents", documentRepository.findByUsernameOrderByUploadedAtDesc(username));

		model.addAttribute("bgvDocuments", bgvDocumentRepository.findByUsernameOrderByCreatedAtDesc(username));

		markInProgress(username, "BGV");

		return "bgv-documents";
	}

}
