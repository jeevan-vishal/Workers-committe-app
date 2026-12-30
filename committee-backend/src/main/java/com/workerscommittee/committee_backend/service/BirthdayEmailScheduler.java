package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.BirthdayEmailLog;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.BirthdayEmailLogRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

@Component
public class BirthdayEmailScheduler {

    private static final Logger log = LoggerFactory.getLogger(BirthdayEmailScheduler.class);
    private static final ZoneId APP_TIME_ZONE = ZoneId.of("Asia/Kolkata");

    private final MemberRepository memberRepository;
    private final BirthdayEmailLogRepository birthdayEmailLogRepository;
    private final EmailService emailService;

    public BirthdayEmailScheduler(MemberRepository memberRepository,
                                  BirthdayEmailLogRepository birthdayEmailLogRepository,
                                  EmailService emailService) {
        this.memberRepository = memberRepository;
        this.birthdayEmailLogRepository = birthdayEmailLogRepository;
        this.emailService = emailService;
    }

    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    public void sendBirthdayEmails() {
        sendBirthdayEmailsNow();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void catchUpBirthdayEmailsOnStartup() {
        Thread thread = new Thread(() -> {
            try {
                Thread.sleep(15000);
                sendBirthdayEmailsNow();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
                log.warn("Startup birthday email catch-up failed", e);
            }
        });
        thread.setName("birthday-email-startup-catchup");
        thread.setDaemon(true);
        thread.start();
    }

    public synchronized Map<String, Integer> sendBirthdayEmailsNow() {
        LocalDate today = LocalDate.now(APP_TIME_ZONE);
        int sent = 0;
        int failed = 0;

        for (Member member : memberRepository.findByIsActiveTrue()) {
            if (member.getDateOfBirth() == null || member.getEmail() == null || member.getEmail().isBlank()) continue;
            if (member.getDateOfBirth().getMonthValue() != today.getMonthValue()
                    || member.getDateOfBirth().getDayOfMonth() != today.getDayOfMonth()) continue;
            if (birthdayEmailLogRepository.existsByMemberIdAndBirthdayDate(member.getId(), today)) continue;

            try {
                emailService.sendBirthdayWish(member);
                birthdayEmailLogRepository.save(new BirthdayEmailLog(
                        member.getId(), today, LocalDateTime.now(APP_TIME_ZONE)));
                sent++;
            } catch (RuntimeException e) {
                log.warn("Birthday email was not sent for member {}", member.getEmployeeId(), e);
                failed++;
            }
        }

        return Map.of("sent", sent, "failed", failed);
    }
}