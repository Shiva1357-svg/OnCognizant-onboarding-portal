package com.onboardone.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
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
import org.springframework.transaction.annotation.Transactional;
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

import com.onboardone.model.BgvCandidateDetails;
import com.onboardone.model.BgvEducationDetails;
import com.onboardone.model.CandidateAccount;
import com.onboardone.model.DocumentRecord;
import com.onboardone.model.OfferResponse;
import com.onboardone.model.OnboardingProgress;
import com.onboardone.repository.BgvCandidateDetailsRepository;
import com.onboardone.repository.BgvDocumentRepository;
import com.onboardone.repository.BgvEducationDetailsRepository;
import com.onboardone.repository.CandidateAccountRepository;
import com.onboardone.repository.DocumentRecordRepository;
import com.onboardone.repository.OfferResponseRepository;
import com.onboardone.repository.OnboardingProgressRepository;
import com.onboardone.service.BgvDocumentService;
import com.onboardone.service.CandidateInvitationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;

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
	private final BgvCandidateDetailsRepository bgvCandidateDetailsRepository;
	private final BgvEducationDetailsRepository bgvEducationDetailsRepository;
	private final BgvDocumentRepository bgvDocumentRepository;
	@Autowired
	BgvDocumentService bgvDocumentService;
	@Autowired
	private CandidateInvitationService candidateInvitationService;

	public PortalController(OfferResponseRepository offerRepository,BgvCandidateDetailsRepository bgvCandidateDetailsRepository,
			BgvEducationDetailsRepository bgvEducationDetailsRepository, DocumentRecordRepository documentRepository,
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
		this.bgvCandidateDetailsRepository = bgvCandidateDetailsRepository;
		this .bgvEducationDetailsRepository = bgvEducationDetailsRepository;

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

@PostMapping("/bgv/personal/save")
public String saveBgvPersonalInformation(
        @ModelAttribute BgvCandidateDetails details,
        Authentication auth,
        RedirectAttributes redirect) {

    String username = auth.getName();

    BgvCandidateDetails existing = bgvCandidateDetailsRepository
            .findByUsername(username)
            .orElseGet(BgvCandidateDetails::new);

    existing.setUsername(username);

    existing.setFirstName(details.getFirstName());
    existing.setMiddleName(details.getMiddleName());
    existing.setLastName(details.getLastName());
    existing.setDateOfBirth(details.getDateOfBirth());
    existing.setGender(details.getGender());
    existing.setEmail(details.getEmail());
    existing.setMobileNumber(details.getMobileNumber());
    existing.setAlternateMobile(details.getAlternateMobile());

    bgvCandidateDetailsRepository.save(existing);

    markCompleted(username, "BGV_PERSONAL");

    redirect.addFlashAttribute(
            "successMessage",
            "Personal information saved successfully.");

    return "redirect:/bgv/documents";
}


@PostMapping("/bgv/pan/save")
public String saveBgvPanDetails(
        @RequestParam String panNumber,
        @RequestParam String panName,
        Authentication auth,
        RedirectAttributes redirect) {

    String username = auth.getName();

    if (panNumber == null || !panNumber.trim().toUpperCase()
            .matches("[A-Z]{5}[0-9]{4}[A-Z]")) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Please enter a valid PAN number.");

        return "redirect:/bgv/documents";
    }

    if (panName == null || panName.isBlank()) {
        redirect.addFlashAttribute(
                "errorMessage",
                "Please enter the name as printed on your PAN card.");

        return "redirect:/bgv/documents";
    }

    BgvCandidateDetails existing = bgvCandidateDetailsRepository
            .findByUsername(username)
            .orElseGet(BgvCandidateDetails::new);

    existing.setUsername(username);
    existing.setPanNumber(panNumber.trim().toUpperCase());
    existing.setPanName(panName.trim());

    bgvCandidateDetailsRepository.save(existing);

    markCompleted(username, "BGV_PAN");

    redirect.addFlashAttribute(
            "successMessage",
            "PAN card details saved successfully.");

    return "redirect:/bgv/documents";
}

@PostMapping("/bgv/address/save")
public String saveBgvAddressDetails(
        @ModelAttribute BgvCandidateDetails details,
        Authentication auth,
        RedirectAttributes redirect) {

    String username = auth.getName();

    // Validate Current Address
    if (details.getCurrentAddressLine1() == null
            || details.getCurrentAddressLine1().isBlank()
            || details.getCurrentCity() == null
            || details.getCurrentCity().isBlank()
            || details.getCurrentPinCode() == null
            || !details.getCurrentPinCode().matches("[0-9]{6}")) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Please provide the required Current Address details.");

        return "redirect:/bgv/documents";
    }

    // Validate Permanent Address
    if (details.getPermanentAddressLine1() == null
            || details.getPermanentAddressLine1().isBlank()
            || details.getPermanentCity() == null
            || details.getPermanentCity().isBlank()
            || details.getPermanentPinCode() == null
            || !details.getPermanentPinCode().matches("[0-9]{6}")) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Please provide the required Permanent Address details.");

        return "redirect:/bgv/documents";
    }

    BgvCandidateDetails existing = bgvCandidateDetailsRepository
            .findByUsername(username)
            .orElseGet(BgvCandidateDetails::new);

    existing.setUsername(username);

    // Current Address
    existing.setCurrentAddressLine1(details.getCurrentAddressLine1());
    existing.setCurrentAddressLine2(details.getCurrentAddressLine2());
    existing.setCurrentAddressLine3(details.getCurrentAddressLine3());
    existing.setCurrentLandmark(details.getCurrentLandmark());
    existing.setCurrentCity(details.getCurrentCity());
    existing.setCurrentCountry(details.getCurrentCountry());
    existing.setCurrentState(details.getCurrentState());
    existing.setCurrentPinCode(details.getCurrentPinCode());
    existing.setCurrentStayFrom(details.getCurrentStayFrom());
    existing.setCurrentStayTo(details.getCurrentStayTo());
    existing.setCurrentLocationType(details.getCurrentLocationType());

    // Permanent Address
    existing.setPermanentAddressLine1(details.getPermanentAddressLine1());
    existing.setPermanentAddressLine2(details.getPermanentAddressLine2());
    existing.setPermanentAddressLine3(details.getPermanentAddressLine3());
    existing.setPermanentLandmark(details.getPermanentLandmark());
    existing.setPermanentCity(details.getPermanentCity());
    existing.setPermanentCountry(details.getPermanentCountry());
    existing.setPermanentState(details.getPermanentState());
    existing.setPermanentPinCode(details.getPermanentPinCode());
    existing.setPermanentStayFrom(details.getPermanentStayFrom());
    existing.setPermanentStayTo(details.getPermanentStayTo());
    existing.setPermanentLocationType(details.getPermanentLocationType());

    bgvCandidateDetailsRepository.save(existing);

    markCompleted(username, "BGV_ADDRESS");

    redirect.addFlashAttribute(
            "successMessage",
            "Current and Permanent Address details saved successfully.");

    return "redirect:/bgv/documents";
}


@PostMapping("/bgv/education/save")
@Transactional
public String saveBgvEducationDetails(
        @RequestParam(required = false) List<String> qualification,
        @RequestParam(required = false) List<String> institution,
        @RequestParam(required = false) List<Integer> yearOfPassing,
        @RequestParam(required = false) List<Double> percentage,
        Authentication auth,
        RedirectAttributes redirect) {

    String username = auth.getName();

    if (qualification == null || qualification.isEmpty()) {
        redirect.addFlashAttribute(
                "errorMessage",
                "Please add at least one education qualification.");

        return "redirect:/bgv/documents";
    }

    if (institution == null || yearOfPassing == null
            || percentage == null
            || qualification.size() != institution.size()
            || qualification.size() != yearOfPassing.size()
            || qualification.size() != percentage.size()) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Education details are incomplete.");

        return "redirect:/bgv/documents";
    }

    List<BgvEducationDetails> educationRecords = new ArrayList<>();

    for (int i = 0; i < qualification.size(); i++) {

        String q = qualification.get(i);
        String college = institution.get(i);
        Integer year = yearOfPassing.get(i);
        Double marks = percentage.get(i);

        if (q == null || q.isBlank()
                || college == null || college.isBlank()
                || year == null || year < 1900
                || year > LocalDate.now().getYear()
                || marks == null || marks < 0 || marks > 100) {

            redirect.addFlashAttribute(
                    "errorMessage",
                    "Please check all education details. Passing year and percentage must be valid.");

            return "redirect:/bgv/documents";
        }

        BgvEducationDetails education = new BgvEducationDetails();

        education.setUsername(username);
        education.setQualification(q.trim());
        education.setInstitution(college.trim());
        education.setYearOfPassing(year);
        education.setPercentage(marks);

        educationRecords.add(education);
    }

    // Replace the candidate's previous education records.
    bgvEducationDetailsRepository.deleteByUsername(username);
    bgvEducationDetailsRepository.saveAll(educationRecords);

    markCompleted(username, "BGV_EDUCATION");

    redirect.addFlashAttribute(
            "successMessage",
            "Education details saved successfully.");

    return "redirect:/bgv/documents";
}
@GetMapping("/bgv")
public String bgv(Authentication auth, Model model) {

    String username = auth.getName();

    model.addAttribute("candidateName", displayName(username));

    CandidateAccount candidate = candidateRepository
            .findByUsernameIgnoreCase(username)
            .orElse(null);

    model.addAttribute("joiningDate",
            candidate != null ? candidate.getJoiningDate() : null);

    // Pass BGV status to Thymeleaf
    model.addAttribute("bgvStatus",
            getSectionStatus(username, "BGV"));

    return "bgv-overview";
}
@GetMapping("/bgv/documents")
public String bgvDocuments(Authentication auth, Model model) {

    String username = auth.getName();

    model.addAttribute("candidateName", displayName(username));

    CandidateAccount currentCandidate = candidateRepository
            .findByUsernameIgnoreCase(username).orElse(null);
    String candidateType = currentCandidate == null ? "EXPERIENCED"
            : currentCandidate.getCandidateType();
    model.addAttribute("candidateType", candidateType);
    model.addAttribute("isFresher", "FRESHER".equalsIgnoreCase(candidateType));

    model.addAttribute("documents",
            documentRepository.findByUsernameOrderByUploadedAtDesc(username));

    model.addAttribute("bgvDocuments",
            bgvDocumentRepository.findByUsernameOrderByCreatedAtDesc(username));

    model.addAttribute("bgvDetails",
            bgvCandidateDetailsRepository.findByUsername(username)
                    .orElseGet(BgvCandidateDetails::new));

    model.addAttribute("educationDetails",
            bgvEducationDetailsRepository
                    .findByUsernameOrderByYearOfPassingDesc(username));

    model.addAttribute("personalStatus",
            getSectionStatus(username, "BGV_PERSONAL"));

    model.addAttribute("educationStatus",
            getSectionStatus(username, "BGV_EDUCATION"));

    model.addAttribute("panStatus",
            getSectionStatus(username, "BGV_PAN"));

    model.addAttribute("addressStatus",
            getSectionStatus(username, "BGV_ADDRESS"));

    markInProgress(username, "BGV");

    return "bgv-documents";
}
	
@GetMapping("/candidate/offer-letter")
public ResponseEntity<Resource> downloadOfferLetter(Authentication auth)
        throws IOException {

    // Step 1: Validate logged-in user
    if (auth == null || auth.getName() == null) {
        System.out.println("Offer download failed: Authentication is null");

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    String username = auth.getName();

    System.out.println("========== OFFER LETTER DOWNLOAD ==========");
    System.out.println("Logged-in username: " + username);

    // Step 2: Find candidate from database
    CandidateAccount candidate = candidateRepository
            .findByUsernameIgnoreCase(username)
            .orElse(null);

    if (candidate == null) {
        System.out.println("Candidate not found: " + username);

        return ResponseEntity.notFound().build();
    }

    // Step 3: Get offer letter filename
    String fileName = candidate.getOfferLetterFileName();

    System.out.println("Candidate ID: " + candidate.getId());
    System.out.println("Offer filename: " + fileName);

    if (fileName == null || fileName.trim().isEmpty()) {
        System.out.println("Offer letter filename is empty");

        return ResponseEntity.notFound().build();
    }

    // Step 4: Resolve the file path
    Path normalizedOfferRoot = offerRoot.toAbsolutePath().normalize();

    Path filePath = normalizedOfferRoot
            .resolve(fileName)
            .normalize();

    System.out.println("Offer root: " + normalizedOfferRoot);
    System.out.println("Full file path: " + filePath);

    // Step 5: Security check
    if (!filePath.startsWith(normalizedOfferRoot)) {
        System.out.println("Invalid offer letter file path");

        return ResponseEntity.badRequest().build();
    }

    // Step 6: Check whether PDF exists
    boolean fileExists = Files.isRegularFile(filePath);

    System.out.println("File exists: " + fileExists);

    if (!fileExists) {
        System.out.println("Offer letter PDF not found on server");

        return ResponseEntity.notFound().build();
    }

    // Step 7: Load PDF resource
    Resource resource = new FileSystemResource(filePath);

    // Step 8: Return PDF as download
    System.out.println("Offer letter download successful");
    System.out.println("===========================================");

    return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"Offer-Letter.pdf\""
            )
            .body(resource);
}



@PostMapping("/offer/respond")
public String respond(
        @RequestParam String decision,
        @RequestParam(required = false) String contactTime,
        @RequestParam(required = false) String phone,
        @RequestParam(required = false) String location,
        Authentication auth,
        RedirectAttributes redirect) {

    String username = auth.getName();

    // Prevent multiple offer responses
    if (offerRepository.existsByUsername(username)) {

        redirect.addFlashAttribute(
                "errorMessage",
                "You have already submitted your offer response. Further changes are not allowed."
        );

        return "redirect:/offer";
    }

    // Validate decision
    if (!"Accept Offer".equals(decision)
            && !"Decline Offer".equals(decision)) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Please select Accept Offer or Decline Offer."
        );

        return "redirect:/offer";
    }

    // Handle offer rejection
    if ("Decline Offer".equals(decision)) {

        offerRepository.save(
                new OfferResponse(
                        username,
                        decision,
                        null,
                        null,
                        null,
                        null
                )
        );

        redirect.addFlashAttribute(
                "successMessage",
                "Your offer response has been submitted."
        );

        return "redirect:/offer";
    }

    // Fetch candidate details from database
    CandidateAccount candidate = candidateRepository
            .findByUsernameIgnoreCase(username)
            .orElse(null);

    if (candidate == null) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Candidate account not found."
        );

        return "redirect:/offer";
    }

    // Always use the joining date assigned by Admin
    LocalDate adminJoiningDate = candidate.getJoiningDate();

    if (adminJoiningDate == null) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Your joining date has not been assigned by Admin. Please contact the administrator."
        );

        return "redirect:/offer";
    }

    // Validate acceptance details
    if (contactTime == null || contactTime.isBlank()
            || phone == null
            || !phone.matches("[0-9+()\\- ]{7,20}")
            || location == null || location.isBlank()) {

        redirect.addFlashAttribute(
                "errorMessage",
                "Please provide all required joining details."
        );

        return "redirect:/offer";
    }

    // Save response using Admin-assigned joining date
    offerRepository.save(
            new OfferResponse(
                    username,
                    decision,
                    adminJoiningDate,
                    contactTime,
                    phone,
                    location
            )
    );

    markCompleted(username, "OFFER");

    redirect.addFlashAttribute(
            "successMessage",
            "Your offer has been successfully accepted."
    );

    return "redirect:/bgv-overview";
}



	@PostMapping("/recruiter")
	public String recruiter(@RequestParam @NotBlank String message, Authentication auth, RedirectAttributes redirect) {
		redirect.addFlashAttribute("successMessage",
				"Your demo recruiter query has been recorded for " + displayName(auth.getName()) + ".");
		return "redirect:/offer";
	}

	@PostMapping("/bgv/upload")
	@Transactional
	public String uploadBgvDocuments(MultipartHttpServletRequest request,
			@RequestParam(value = "unavailableDocs", required = false) List<String> unavailableDocs,
			@RequestParam(value = "employerNames", required = false) List<String> employerNames,
			Authentication auth, RedirectAttributes redirect) {

		String username = auth.getName();
		CandidateAccount currentCandidate = candidateRepository
				.findByUsernameIgnoreCase(username).orElse(null);
		boolean fresher = currentCandidate != null
				&& "FRESHER".equalsIgnoreCase(currentCandidate.getCandidateType());
		String[] docTypes = request.getParameterValues("docTypes");
		String[] employerTypes = request.getParameterValues("employerTypes");
		String[] employerIndexes = request.getParameterValues("employerIndexes");
		Set<String> unavailable = unavailableDocs == null
				? Collections.emptySet() : new HashSet<>(unavailableDocs);

		try {
			if (docTypes == null || employerTypes == null || employerIndexes == null
					|| docTypes.length == 0 || docTypes.length != employerTypes.length
					|| docTypes.length != employerIndexes.length) {
				throw new IllegalArgumentException("The document form is incomplete. Please refresh and try again.");
			}

			List<BgvUploadRow> rows = new ArrayList<>();
			Map<Integer, Integer> previousRowCounters = new LinkedHashMap<>();

			// Validate every row before persisting any document.
			for (int i = 0; i < docTypes.length; i++) {
				String type = docTypes[i] == null ? "" : docTypes[i].trim();
				String category = employerTypes[i] == null ? "" : employerTypes[i].trim();
				if (fresher && ("CURRENT".equals(category) || "PREVIOUS".equals(category))) {
					throw new IllegalArgumentException("Employment documents are not required for fresher candidates.");
				}
				int employerIndex;
				try {
					employerIndex = Integer.parseInt(employerIndexes[i]);
				} catch (Exception ex) {
					throw new IllegalArgumentException("Invalid document row information. Please refresh the page.");
				}

				String unavailableKey;
				String remarksKey;
				String employerName = null;
				List<MultipartFile> rowFiles;

				if ("PREVIOUS".equals(category)) {
					int rowNumber = previousRowCounters.getOrDefault(employerIndex, 0);
					previousRowCounters.put(employerIndex, rowNumber + 1);
					String rowKey = employerIndex + "_" + rowNumber;
					rowFiles = nonEmptyFiles(request.getFiles("upload_" + i));
					unavailableKey = rowKey;
					remarksKey = "remarks_" + rowKey;
					if (employerNames != null && employerIndex > 0 && employerIndex <= employerNames.size()) {
						employerName = employerNames.get(employerIndex - 1);
					}
					if (employerName == null || employerName.isBlank()) {
						throw new IllegalArgumentException("Please enter the previous employer name for employer " + employerIndex + ".");
					}
				} else {
					rowFiles = nonEmptyFiles(request.getFiles("upload_" + i));
					if ("CURRENT".equals(category)) {
						int keyIndex = currentCategoryIndex(employerTypes, i);
						unavailableKey = String.valueOf(keyIndex);
						remarksKey = "remarks_" + keyIndex;
					} else if ("DATABASE".equals(category)) {
						unavailableKey = "database_" + employerIndex;
						remarksKey = "remarks_database_" + employerIndex;
					} else if ("OTHER".equals(category)) {
						unavailableKey = "other_" + employerIndex;
						remarksKey = "remarks_other_" + employerIndex;
					} else if ("EDUCATION".equals(category)) {
						String suffix = type.replaceAll("[^a-zA-Z0-9]+", "_");
						unavailableKey = "education_" + employerIndex + "_" + suffix;
						if (!unavailable.contains(unavailableKey)) unavailableKey = "education_" + employerIndex;
						remarksKey = "remarks_education_" + employerIndex + "_" + suffix;
						if (request.getParameter(remarksKey) == null) remarksKey = "remarks_education_" + employerIndex;
					} else {
						throw new IllegalArgumentException("Invalid document category: " + category);
					}
				}

				boolean hasFile = !rowFiles.isEmpty();
				boolean isUnavailable = unavailable.contains(unavailableKey);
				String remarks = request.getParameter(remarksKey);
				if (hasFile == isUnavailable) {
					throw new IllegalArgumentException(type + ": Upload a file OR mark it unavailable.");
				}
				if (isUnavailable && (remarks == null || remarks.isBlank())) {
					throw new IllegalArgumentException(type + ": Please provide a reason in Remarks.");
				}
				rows.add(new BgvUploadRow(type, category, employerName, employerIndex,
						rowFiles, remarks, isUnavailable));
			}

			for (BgvUploadRow row : rows) {
				if (row.unavailable) {
					bgvDocumentService.markUnavailable(username, row.documentType, row.remarks,
							row.employerType, row.employerName, row.employerIndex);
				} else {
					for (MultipartFile file : row.files) {
						bgvDocumentService.uploadDocument(username, row.documentType, file,
								row.remarks, row.employerType, row.employerName, row.employerIndex);
					}
				}
			}

			// Mark the dashboard BGV section complete only after every document row is saved.
			markCompleted(username, "BGV");

			redirect.addFlashAttribute("successMessage", "BGV documents submitted successfully.");
			return "redirect:/bgv/submission-success";
		} catch (IllegalArgumentException | IOException ex) {
			redirect.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/bgv/documents";
	}

	@GetMapping("/bgv/submission-success")
	public String bgvSubmissionSuccess(Authentication auth, Model model) {
		model.addAttribute("candidateName", displayName(auth.getName()));
		return "bgv-submission-success";
	}

	private List<MultipartFile> nonEmptyFiles(List<MultipartFile> files) {
		if (files == null) return Collections.emptyList();
		return files.stream().filter(file -> file != null && !file.isEmpty()).toList();
	}

	private int currentCategoryIndex(String[] employerTypes, int rowIndex) {
		int count = -1;
		for (int i = 0; i <= rowIndex; i++) {
			if ("CURRENT".equals(employerTypes[i])) count++;
		}
		return count;
	}

	private static class BgvUploadRow {
		private final String documentType;
		private final String employerType;
		private final String employerName;
		private final Integer employerIndex;
		private final List<MultipartFile> files;
		private final String remarks;
		private final boolean unavailable;
		private BgvUploadRow(String documentType, String employerType, String employerName,
				Integer employerIndex, List<MultipartFile> files, String remarks, boolean unavailable) {
			this.documentType = documentType;
			this.employerType = employerType;
			this.employerName = employerName;
			this.employerIndex = employerIndex;
			this.files = files;
			this.remarks = remarks;
			this.unavailable = unavailable;
		}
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
		return "redirect:/login";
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
		return "redirect:/bgv";
	}

	@GetMapping("/prejoining")
	public String prejoining(Authentication auth, Model model) {

	    String username = auth.getName();

	    // Allow access only after BGV completion
	    String bgvStatus = getSectionStatus(username, "BGV");

	    if (!"Completed".equalsIgnoreCase(bgvStatus)) {
	        return "redirect:/dashboard";
	    }

	    model.addAttribute("candidateName", displayName(username));

	    model.addAttribute("latestOffer",
	            offerRepository.findByUsernameOrderBySubmittedAtDesc(username)
	                    .stream()
	                    .findFirst()
	                    .orElse(null));

	    model.addAttribute("submitted", false);

	    markInProgress(username, "PREJOINING");

	    return "prejoining";
	}

	@PostMapping("/prejoining/complete")
	public String completePrejoining(
	        Authentication auth,
	        RedirectAttributes redirect) {

	    String username = auth.getName();

	    // Recheck BGV before allowing completion
	    String bgvStatus = getSectionStatus(username, "BGV");

	    if (!"Completed".equalsIgnoreCase(bgvStatus)) {

	        redirect.addFlashAttribute(
	                "errorMessage",
	                "Please complete BGV before proceeding to Pre-Joining.");

	        return "redirect:/dashboard";
	    }

	    markCompleted(username, "PREJOINING");

	    redirect.addFlashAttribute(
	            "successMessage",
	            "Your demo pre-joining details have been marked as submitted.");

	    return "redirect:/prejoining?completed";
	}



@PostMapping("/admin/candidates/new")
public String createCandidate(
        @RequestParam String candidateName,
        @RequestParam String username,
        @RequestParam("profilePhoto") MultipartFile profilePhoto,
        @RequestParam("offerLetter") MultipartFile offerLetter,
        @RequestParam LocalDate joiningDate,
        @RequestParam String joiningLocation,
        @RequestParam(defaultValue = "EXPERIENCED") String candidateType,
        RedirectAttributes redirect) {

    String cleanUser = username == null ? "" : username.trim().toLowerCase();
    String cleanCandidateType = candidateType == null ? "" : candidateType.trim().toUpperCase();
    if (!Set.of("FRESHER", "EXPERIENCED").contains(cleanCandidateType)) {
        redirect.addFlashAttribute("errorMessage", "Please select Fresher or Experienced.");
        return "redirect:/admin/candidates/new";
    }

    if (!cleanUser.matches("[a-z0-9._%+@-]{4,80}") || !cleanUser.contains("@")) {
        redirect.addFlashAttribute("errorMessage", "Please enter a valid candidate email.");
        return "redirect:/admin/candidates/new";
    }

    if ("admin".equalsIgnoreCase(cleanUser)
            || candidateRepository.existsByUsernameIgnoreCase(cleanUser)) {
        redirect.addFlashAttribute("errorMessage",
                "A candidate account already exists for this email.");
        return "redirect:/admin/candidates/new";
    }

    if (candidateName == null || candidateName.isBlank()
            || candidateName.trim().length() > 150) {
        redirect.addFlashAttribute("errorMessage", "Please enter a valid candidate name.");
        return "redirect:/admin/candidates/new";
    }

    if (offerLetter == null || offerLetter.isEmpty()) {
        redirect.addFlashAttribute("errorMessage", "Please upload the offer letter.");
        return "redirect:/admin/candidates/new";
    }

    if (offerLetter.getSize() > 10 * 1024 * 1024) {
        redirect.addFlashAttribute("errorMessage", "Offer letter must not exceed 10 MB.");
        return "redirect:/admin/candidates/new";
    }

    String offerOriginalName = offerLetter.getOriginalFilename();
    String offerExtension = (offerOriginalName != null && offerOriginalName.contains("."))
            ? offerOriginalName.substring(offerOriginalName.lastIndexOf('.') + 1).toLowerCase()
            : "";

    if (!"pdf".equals(offerExtension)
            || !"application/pdf".equalsIgnoreCase(offerLetter.getContentType())) {
        redirect.addFlashAttribute("errorMessage", "Only PDF offer letters are allowed.");
        return "redirect:/admin/candidates/new";
    }

    if (profilePhoto == null || profilePhoto.isEmpty()) {
        redirect.addFlashAttribute("errorMessage", "Please upload a candidate profile photo.");
        return "redirect:/admin/candidates/new";
    }

    if (profilePhoto.getSize() > 2 * 1024 * 1024) {
        redirect.addFlashAttribute("errorMessage", "Profile photo must not exceed 2 MB.");
        return "redirect:/admin/candidates/new";
    }

    String originalName = profilePhoto.getOriginalFilename();
    String extension = (originalName != null && originalName.contains("."))
            ? originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase()
            : "";

    if (!java.util.Set.of("jpg", "jpeg", "png").contains(extension)) {
        redirect.addFlashAttribute("errorMessage",
                "Only JPG, JPEG and PNG profile photos are allowed.");
        return "redirect:/admin/candidates/new";
    }

    if (joiningLocation == null || joiningLocation.isBlank()
            || joiningLocation.trim().length() > 150) {
        redirect.addFlashAttribute("errorMessage", "Please enter a valid joining location.");
        return "redirect:/admin/candidates/new";
    }

    String photoFileName = UUID.randomUUID() + "." + extension;
    String offerFileName = UUID.randomUUID() + ".pdf";
    Path photoDestination = photoRoot.resolve(photoFileName).normalize();
    Path offerDestination = offerRoot.resolve(offerFileName).normalize();

    try {
        if (!photoDestination.startsWith(photoRoot)
                || !offerDestination.startsWith(offerRoot)) {
            throw new IOException("Invalid upload path");
        }

        Files.copy(offerLetter.getInputStream(), offerDestination,
                StandardCopyOption.REPLACE_EXISTING);
        Files.copy(profilePhoto.getInputStream(), photoDestination,
                StandardCopyOption.REPLACE_EXISTING);

        // Candidate sets their own password through the emailed registration link.
        CandidateAccount candidate = new CandidateAccount(cleanUser, null);
        candidate.setPhotoFileName(photoFileName);
        candidate.setCandidateName(candidateName.trim());
        candidate.setCandidateType(cleanCandidateType);
        candidate.setOfferLetterFileName(offerFileName);
        candidate.setJoiningDate(joiningDate);
        candidate.setJoiningLocation(joiningLocation.trim());

        candidate.setMustChangePassword(false);
        candidate.setRegistrationCompleted(false);
        candidate.setEmailVerified(false);
        candidate.setMfaEnabled(false);

        // Generate and save a unique registration link. Admin shares it with the candidate.
        String registrationLink = candidateInvitationService.createRegistrationLink(candidate);

        redirect.addFlashAttribute("successMessage",
                "Candidate account created. Share the registration link with " + cleanUser + ".");
        redirect.addFlashAttribute("registrationLink", registrationLink);

    } catch (Exception ex) {
        try {
            Files.deleteIfExists(photoDestination);
            Files.deleteIfExists(offerDestination);
        } catch (IOException cleanupException) {
            // Best-effort cleanup; preserve the original exception.
        }

        org.slf4j.LoggerFactory.getLogger(PortalController.class)
                .error("Unable to create candidate or generate registration link for {}",
                        cleanUser, ex);

        redirect.addFlashAttribute("errorMessage",
                "Candidate creation or registration link generation failed. Check the application console.");
    }

    return "redirect:/admin/candidates/new";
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

	

}
