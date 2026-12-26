package com.workerscommittee.committee_backend.service;

import tools.jackson.databind.JsonNode;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class PasswordResetService {

    private static final Duration REQUEST_COOLDOWN = Duration.ofSeconds(60);
    private static final Duration USED_CODE_TTL = Duration.ofMinutes(15);
    private static final String INVALID_CODE_MESSAGE = "Invalid or expired verification code.";

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestClient restClient = RestClient.create();
    private final ConcurrentMap<Long, Instant> lastRequests = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Instant> usedCodes = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, Object> confirmationLocks = new ConcurrentHashMap<>();

    @Value("${twilio.account-sid:}")
    private String accountSid;

    @Value("${twilio.auth-token:}")
    private String authToken;

    @Value("${twilio.verify-service-sid:}")
    private String verifyServiceSid;

    public PasswordResetService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void requestCode(String employeeId) {
        requireConfiguration();
        memberRepository.findByEmployeeId(employeeId.trim())
                .filter(Member::isActive)
                .ifPresent(member -> {
                    if (member.getPhoneNumber() == null || member.getPhoneNumber().isBlank()) return;

                    Instant now = Instant.now();
                    Instant lastRequest = lastRequests.get(member.getId());
                    if (lastRequest != null && lastRequest.plus(REQUEST_COOLDOWN).isAfter(now)) return;

                    String phone;
                    try {
                        phone = toE164(member.getPhoneNumber());
                    } catch (IllegalArgumentException ex) {
                        return;
                    }

                    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
                    form.add("To", phone);
                    form.add("Channel", "sms");
                    try {
                        restClient.post()
                                .uri(verificationUrl("Verifications"))
                                .headers(headers -> headers.setBasicAuth(accountSid, authToken))
                                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                                .body(form)
                                .retrieve()
                                .toBodilessEntity();
                        lastRequests.put(member.getId(), now);
                    } catch (RestClientException ex) {
                        throw new IllegalStateException("Could not send a verification code. Please try again later.");
                    }
                });
    }

    public void confirmReset(String employeeId, String code, String newPassword) {
        requireConfiguration();
        Member member = memberRepository.findByEmployeeId(employeeId.trim())
                .filter(Member::isActive)
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE_MESSAGE));

        String usedCodeKey = member.getId() + ":" + code;
        Object lock = confirmationLocks.computeIfAbsent(member.getId(), ignored -> new Object());
        synchronized (lock) {
            Instant now = Instant.now();
            usedCodes.entrySet().removeIf(entry -> entry.getValue().plus(USED_CODE_TTL).isBefore(now));
            if (usedCodes.containsKey(usedCodeKey)) {
                throw new IllegalArgumentException(INVALID_CODE_MESSAGE);
            }

            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("To", toE164(member.getPhoneNumber()));
            form.add("Code", code);

            JsonNode result;
            try {
                result = restClient.post()
                        .uri(verificationUrl("VerificationCheck"))
                        .headers(headers -> headers.setBasicAuth(accountSid, authToken))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form)
                        .retrieve()
                        .body(JsonNode.class);
            } catch (RestClientException ex) {
                throw new IllegalArgumentException(INVALID_CODE_MESSAGE);
            }

            if (result == null || !result.path("valid").asBoolean(false)
                    || !"approved".equals(result.path("status").asText())) {
                throw new IllegalArgumentException(INVALID_CODE_MESSAGE);
            }

            member.setPasswordHash(passwordEncoder.encode(newPassword));
            memberRepository.save(member);
            usedCodes.put(usedCodeKey, now);
        }
    }

    private void requireConfiguration() {
        if (accountSid.isBlank() || authToken.isBlank() || verifyServiceSid.isBlank()) {
            throw new IllegalStateException("SMS password recovery is not configured. Please contact an administrator.");
        }
    }

    private String verificationUrl(String resource) {
        return "https://verify.twilio.com/v2/Services/" + verifyServiceSid + "/" + resource;
    }

    private String toE164(String phoneNumber) {
        String trimmed = phoneNumber.trim();
        String digits = trimmed.replaceAll("\\D", "");
        String normalized;
        if (trimmed.startsWith("+")) {
            normalized = "+" + digits;
        } else if (digits.length() == 10) {
            normalized = "+91" + digits;
        } else if (digits.length() == 11 && digits.startsWith("0")) {
            normalized = "+91" + digits.substring(1);
        } else if (digits.length() == 12 && digits.startsWith("91")) {
            normalized = "+" + digits;
        } else {
            throw new IllegalArgumentException("Phone number must be in international format.");
        }

        if (!normalized.matches("\\+[1-9]\\d{7,14}")) {
            throw new IllegalArgumentException("Phone number must be in international format.");
        }
        return normalized;
    }
}