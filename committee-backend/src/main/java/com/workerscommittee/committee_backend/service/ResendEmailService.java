package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.Member;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Service
public class ResendEmailService {

    private static final Logger log = LoggerFactory.getLogger(ResendEmailService.class);
    private final RestClient restClient = RestClient.create();

    @Value("${resend.api-key:}")
    private String apiKey;

    @Value("${resend.from-email:}")
    private String fromEmail;

    public void sendWelcomeEmail(Member member) {
        if (member.getEmail() == null || member.getEmail().isBlank()) return;
        if (apiKey == null || apiKey.isBlank() || fromEmail == null || fromEmail.isBlank()) {
            log.info("Resend is not configured; skipping welcome email for member {}", member.getEmployeeId());
            return;
        }

        String name = member.getFullName() == null ? "there" : member.getFullName();
        Map<String, Object> payload = Map.of(
                "from", fromEmail,
                "to", List.of(member.getEmail()),
                "subject", "Welcome to Workers Committee",
                "text", "Hello " + name + ",\n\n"
                        + "Your Workers Committee account has been created. You can now sign in using your employee ID.\n\n"
                        + "Regards,\nWorkers Committee"
        );

        try {
            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Could not send welcome email for member {}", member.getEmployeeId(), e);
        }
    }
}