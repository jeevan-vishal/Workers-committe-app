package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.Member;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${mail.from:}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendWelcomeEmail(Member member) {
        if (member.getEmail() == null || member.getEmail().isBlank()) return;
        if (!isConfigured()) {
            log.info("Gmail SMTP is not configured; skipping welcome email for member {}", member.getEmployeeId());
            return;
        }

        String name = member.getFullName() == null ? "there" : member.getFullName();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(member.getEmail());
        message.setSubject("Welcome to Workers Committee");
        message.setText("Hello " + name + ",\n\n"
                + "Your Workers Committee account has been created. You can now sign in using your employee ID.\n\n"
                + "Regards,\nWorkers Committee");

        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.warn("Could not send welcome email for member {}", member.getEmployeeId(), e);
        }
    }

    public void sendPasswordResetCode(Member member, String code) {
        if (!isConfigured()) {
            throw new IllegalStateException("Gmail email delivery is not configured. Contact an administrator.");
        }

        String name = member.getFullName() == null ? "there" : member.getFullName();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(member.getEmail());
        message.setSubject("Workers Committee password reset code");
        message.setText("Hello " + name + ",\n\n"
                + "Your password reset code is " + code + ". It expires in 10 minutes.\n\n"
                + "If you did not request this, you can ignore this email.");

        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.warn("Could not send a password reset email for member {}", member.getEmployeeId(), e);
            throw new IllegalStateException("Could not send the password reset email. Try again later.");
        }
    }

    public void sendBirthdayWish(Member member) {
        if (member.getEmail() == null || member.getEmail().isBlank()) return;
        if (!isConfigured()) {
            throw new IllegalStateException("Gmail SMTP is not configured for birthday email.");
        }

        String name = member.getFullName() == null ? "there" : member.getFullName();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(member.getEmail());
        message.setSubject("Happy Birthday from Workers Committee");
        message.setText("Hello " + name + ",\n\n"
                + "Wishing you a very happy birthday, good health, and a wonderful year ahead!\n\n"
                + "Warm wishes,\nWorkers Committee");

        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.warn("Could not send birthday email for member {}", member.getEmployeeId(), e);
            throw new IllegalStateException("Could not send the birthday email.");
        }
    }

    private boolean isConfigured() {
        return fromEmail != null && !fromEmail.isBlank();
    }
}