
package com.onboardone.controller;

import java.io.IOException;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.google.zxing.WriterException;
import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;
import com.onboardone.service.TotpService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/mfa")
public class MfaController {

    private final CandidateAccountRepository candidateRepository;
    private final TotpService totpService;

    public MfaController(
            CandidateAccountRepository candidateRepository,
            TotpService totpService) {

        this.candidateRepository = candidateRepository;
        this.totpService = totpService;
    }


private String validateOnboarding(CandidateAccount candidate) {

    if (candidate == null) {
        return "redirect:/login";
    }

    if (!candidate.isRegistrationCompleted()) {
        return "redirect:/login?registrationRequired";
    }

    if (candidate.isMustChangePassword()) {
        return "redirect:/change-password";
    }

    // Email OTP is temporarily skipped.
    // Keep the email verification implementation for later.

    if (!candidate.isTermsAccepted()) {
        return "redirect:/terms";
    }

    return null;
}


    // Display authenticator setup page
    @GetMapping("/setup")
    public String setup(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(userDetails.getUsername())
                .orElse(null);

        String redirect = validateOnboarding(candidate);

        if (redirect != null) {
            return redirect;
        }

        if (candidate.isMfaEnabled()) {
            return "redirect:/dashboard";
        }

        String pendingSecret =
                (String) session.getAttribute("PENDING_TOTP_SECRET");

        if (pendingSecret == null) {
            pendingSecret = totpService.generateSecret();

            session.setAttribute(
                    "PENDING_TOTP_SECRET",
                    pendingSecret
            );
        }

        model.addAttribute("candidateEmail", candidate.getUsername());

        return "mfa-setup";
    }

    // Generate authenticator QR code
    @GetMapping(value = "/qr", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> qrCode(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session) throws WriterException, IOException {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(userDetails.getUsername())
                .orElse(null);

        if (validateOnboarding(candidate) != null
                || candidate.isMfaEnabled()) {
            return ResponseEntity.notFound().build();
        }

        String secret =
                (String) session.getAttribute("PENDING_TOTP_SECRET");

        if (secret == null) {
            return ResponseEntity.badRequest().build();
        }

        String otpAuthUrl = totpService.generateOtpAuthUrl(
                candidate.getUsername(),
                secret
        );

        byte[] qrImage = totpService.generateQrCode(otpAuthUrl);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(qrImage);
    }

    // Enable MFA after successful authenticator verification
    @PostMapping("/enable")
    public String enableMfa(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("code") String code,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(userDetails.getUsername())
                .orElse(null);

        String redirect = validateOnboarding(candidate);

        if (redirect != null) {
            return redirect;
        }

        if (candidate.isMfaEnabled()) {
            return "redirect:/mfa/verify";
        }

        String pendingSecret =
                (String) session.getAttribute("PENDING_TOTP_SECRET");

        if (pendingSecret == null) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Your setup session expired. Please try again."
            );

            return "redirect:/mfa/setup";
        }

        if (!totpService.verifyCode(pendingSecret, code)) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Invalid authenticator code. Please try again."
            );

            return "redirect:/mfa/setup";
        }

        candidate.setTotpSecret(pendingSecret);
        candidate.setMfaEnabled(true);

        candidateRepository.save(candidate);

        session.setAttribute("MFA_VERIFIED", true);
        session.removeAttribute("PENDING_TOTP_SECRET");

        redirectAttributes.addFlashAttribute(
                "success",
                "Microsoft Authenticator has been configured successfully."
        );

        return "redirect:/dashboard";
    }

    // Display authenticator verification page
    @GetMapping("/verify")
    public String verifyPage(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(userDetails.getUsername())
                .orElse(null);

        String redirect = validateOnboarding(candidate);

        if (redirect != null) {
            return redirect;
        }

        if (candidate == null || !candidate.isMfaEnabled()) {
            return "redirect:/mfa/setup";
        }

        return "mfa-verify";
    }

    // Verify authenticator code during subsequent login
    @PostMapping("/verify")
    public String verifyMfa(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("code") String code,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(userDetails.getUsername())
                .orElse(null);

        String redirect = validateOnboarding(candidate);

        if (redirect != null) {
            return redirect;
        }

        if (candidate == null
                || !candidate.isMfaEnabled()
                || candidate.getTotpSecret() == null) {

            return "redirect:/mfa/setup";
        }

        if (!totpService.verifyCode(candidate.getTotpSecret(), code)) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Invalid authenticator code. Please try again."
            );

            return "redirect:/mfa/verify";
        }

        session.setAttribute("MFA_VERIFIED", true);

        return "redirect:/dashboard";
    }
}
