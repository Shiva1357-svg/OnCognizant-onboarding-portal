package com.onboardone.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;

@Service
public class TotpService {

    private final GoogleAuthenticator googleAuthenticator =
            new GoogleAuthenticator();

    private static final String ISSUER = "OnboardOne";

    public String generateSecret() {
        GoogleAuthenticatorKey credentials =
                googleAuthenticator.createCredentials();
        return credentials.getKey();
    }

    /**
     * Creates a standard TOTP provisioning URI.
     * The parameters match the GoogleAuthenticator verification defaults:
     * HMAC-SHA1, six digits and a 30-second time step.
     */
    public String generateOtpAuthUrl(String email, String secret) {

        String encodedAccount = URLEncoder.encode(
                email, StandardCharsets.UTF_8
        ).replace("+", "%20");

        String encodedIssuer = URLEncoder.encode(
                ISSUER, StandardCharsets.UTF_8
        ).replace("+", "%20");

        return "otpauth://totp/"
                + encodedIssuer + ":" + encodedAccount
                + "?secret=" + secret
                + "&issuer=" + encodedIssuer
                + "&algorithm=SHA1"
                + "&digits=6"
                + "&period=30";
    }

    /**
     * Encodes the otpauth URI itself into a PNG QR code.
     */
    public byte[] generateQrCode(String otpAuthUrl)
            throws WriterException, IOException {

        Map<EncodeHintType, Object> hints =
                new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 4);
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());

        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(
                otpAuthUrl,
                BarcodeFormat.QR_CODE,
                320,
                320,
                hints
        );

        try (ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(
                    bitMatrix, "PNG", outputStream
            );
            return outputStream.toByteArray();
        }
    }

    public boolean verifyCode(String secret, String code) {

        if (secret == null || secret.isBlank()
                || code == null || !code.matches("\\d{6}")) {
            return false;
        }

        try {
            return googleAuthenticator.authorize(
                    secret, Integer.parseInt(code)
            );
        } catch (NumberFormatException exception) {
            return false;
        }
    }
}
