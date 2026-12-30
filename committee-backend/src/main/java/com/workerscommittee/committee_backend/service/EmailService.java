package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.Member;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_ENDPOINT = "https://api.brevo.com/v3/smtp/email";

    private final JavaMailSender mailSender;
    private HttpClient httpClient;

    @Value("${mail.from:}")
    private String fromEmail;

    @Value("${mail.from-name:Workers Committee}")
    private String fromName;

    @Value("${brevo.api-key:}")
    private String brevoApiKey;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    public void sendWelcomeEmail(Member member) {
        if (member.getEmail() == null || member.getEmail().isBlank()) return;
        if (!isConfigured()) {
            log.info("Email sender is not configured; skipping welcome email for member {}", member.getEmployeeId());
            return;
        }

        String name = member.getFullName() == null || member.getFullName().isBlank() ? "Member" : member.getFullName();
        String text = "Dear " + name + ",\n\n"
                + "Welcome to Workers Committee! Your account has been created successfully.\n\n"
                + "Employee ID: " + member.getEmployeeId() + "\n"
                + "You can sign in to the Workers Committee portal using your Employee ID and password.\n\n"
                + "Warm regards,\nWorkers Committee";

        try {
            send(member.getEmail(), name, "Welcome to Workers Committee", text);
        } catch (Exception e) {
            log.warn("Could not send welcome email for member {}: {}", member.getEmployeeId(), e.getMessage());
        }
    }

    public void sendPasswordResetCode(Member member, String code) {
        if (!isConfigured()) {
            throw new IllegalStateException("Email delivery is not configured. Contact an administrator.");
        }

        String name = member.getFullName() == null || member.getFullName().isBlank() ? "Member" : member.getFullName();
        String text = "Dear " + name + ",\n\n"
                + "Your Workers Committee password reset verification code is: " + code + "\n\n"
                + "This code expires in 10 minutes. If you did not request this, you can ignore this email.\n\n"
                + "Regards,\nWorkers Committee";

        try {
            send(member.getEmail(), name, "Workers Committee password reset code", text);
        } catch (Exception e) {
            log.warn("Could not send a password reset email for member {}: {}", member.getEmployeeId(), e.getMessage());
            throw new IllegalStateException("Could not send the password reset email. Try again later.");
        }
    }

    public void sendBirthdayWish(Member member) {
        if (member.getEmail() == null || member.getEmail().isBlank()) return;
        if (!isConfigured()) {
            throw new IllegalStateException("Email sender is not configured for birthday email.");
        }

        String name = member.getFullName() == null || member.getFullName().isBlank() ? "Member" : member.getFullName();
        String text = "Dear " + name + ",\n\n"
                + "Happy Birthday!\n\n"
                + "On behalf of everyone at Workers Committee, we wish you a very happy birthday, "
                + "good health, happiness, and a wonderful year ahead.\n\n"
                + "Warm wishes,\nWorkers Committee";

        try {
            send(member.getEmail(), name, "Happy Birthday from Workers Committee", text);
        } catch (Exception e) {
            log.warn("Could not send birthday email for member {}: {}", member.getEmployeeId(), e.getMessage());
            throw new IllegalStateException("Could not send the birthday email.");
        }
    }

    private void send(String toEmail, String toName, String subject, String text) throws Exception {
        if (brevoApiKey != null && !brevoApiKey.isBlank()) {
            sendViaBrevo(toEmail, toName, subject, text);
        } else {
            mailSender.send(buildMessage(toEmail, subject, text));
        }
    }

    private void sendViaBrevo(String toEmail, String toName, String subject, String text) throws IOException, InterruptedException {
        String senderName = effectiveFromName();
        String senderEmail = fromEmail.trim();
        StringBuilder json = new StringBuilder();
        json.append("{\"sender\":{\"name\":\"").append(jsonEscape(senderName))
                .append("\",\"email\":\"").append(jsonEscape(senderEmail)).append("\"},");
        json.append("\"to\":[{\"email\":\"").append(jsonEscape(toEmail.trim())).append("\"");
        if (toName != null && !toName.isBlank()) {
            json.append(",\"name\":\"").append(jsonEscape(toName)).append("\"");
        }
        json.append("}],");
        json.append("\"replyTo\":{\"email\":\"").append(jsonEscape(senderEmail))
                .append("\",\"name\":\"").append(jsonEscape(senderName)).append("\"},");
        json.append("\"subject\":\"").append(jsonEscape(subject)).append("\",");
        json.append("\"textContent\":\"").append(jsonEscape(text)).append("\"}");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BREVO_ENDPOINT))
                .timeout(Duration.ofSeconds(15))
                .header("api-key", brevoApiKey.trim())
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.toString(), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Brevo email API returned HTTP " + response.statusCode() + ": " + response.body());
        }
        log.info("Email '{}' sent via Brevo HTTPS API to {}", subject, toEmail);
    }

    private MimeMessage buildMessage(String to, String subject, String text) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
        try {
            helper.setFrom(fromEmail, effectiveFromName());
        } catch (Exception e) {
            throw new MessagingException("Invalid from address", e);
        }
        helper.setReplyTo(fromEmail);
        helper.setTo(to.trim());
        helper.setSubject(subject);
        helper.setText(text, false);
        return message;
    }

    private String effectiveFromName() {
        return fromName == null || fromName.isBlank() ? "Workers Committee" : fromName.trim();
    }

    private String jsonEscape(String value) {
        StringBuilder out = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.toString();
    }

    private boolean isConfigured() {
        return fromEmail != null && !fromEmail.isBlank();
    }
}
