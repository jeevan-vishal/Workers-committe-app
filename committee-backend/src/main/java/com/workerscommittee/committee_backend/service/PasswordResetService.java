package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class PasswordResetService {

    private static final Duration REQUEST_COOLDOWN = Duration.ofSeconds(60);
    private static final Duration CODE_TTL = Duration.ofMinutes(10);
    private static final int MAX_ATTEMPTS = 5;
    private static final String INVALID_CODE_MESSAGE = "Invalid or expired verification code.";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final ConcurrentMap<Long, Instant> lastRequests = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, VerificationCode> verificationCodes = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, Object> confirmationLocks = new ConcurrentHashMap<>();

    public PasswordResetService(MemberRepository memberRepository, PasswordEncoder passwordEncoder,
                                EmailService emailService) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    public void requestCode(String email) {
        memberRepository.findByEmailIgnoreCase(email.trim())
                .filter(Member::isActive)
                .ifPresent(member -> {
                    Instant now = Instant.now();
                    Instant lastRequest = lastRequests.get(member.getId());
                    if (lastRequest != null && lastRequest.plus(REQUEST_COOLDOWN).isAfter(now)) return;

                    String code = String.format("%06d", RANDOM.nextInt(1_000_000));
                    emailService.sendPasswordResetCode(member, code);
                    verificationCodes.put(member.getId(), new VerificationCode(
                            passwordEncoder.encode(code), now.plus(CODE_TTL), 0));
                    lastRequests.put(member.getId(), now);
                });
    }

    public void confirmReset(String email, String code, String newPassword) {
        Member member = memberRepository.findByEmailIgnoreCase(email.trim())
                .filter(Member::isActive)
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE_MESSAGE));

        Object lock = confirmationLocks.computeIfAbsent(member.getId(), ignored -> new Object());
        synchronized (lock) {
            Instant now = Instant.now();
            VerificationCode verificationCode = verificationCodes.get(member.getId());
            if (verificationCode == null || verificationCode.expiresAt().isBefore(now)
                    || verificationCode.attempts() >= MAX_ATTEMPTS) {
                verificationCodes.remove(member.getId());
                throw new IllegalArgumentException(INVALID_CODE_MESSAGE);
            }

            if (!passwordEncoder.matches(code, verificationCode.codeHash())) {
                if (verificationCode.attempts() + 1 >= MAX_ATTEMPTS) {
                    verificationCodes.remove(member.getId());
                } else {
                    verificationCodes.put(member.getId(), new VerificationCode(
                            verificationCode.codeHash(), verificationCode.expiresAt(), verificationCode.attempts() + 1));
                }
                throw new IllegalArgumentException(INVALID_CODE_MESSAGE);
            }

            member.setPasswordHash(passwordEncoder.encode(newPassword));
            memberRepository.save(member);
            verificationCodes.remove(member.getId());
        }
    }

    private record VerificationCode(String codeHash, Instant expiresAt, int attempts) {}
}