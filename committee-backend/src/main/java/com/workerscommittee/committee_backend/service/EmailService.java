package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.Member;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${mail.from:}")
    private String fromEmail;

    @Value("${mail.from-name:Workers Committee}")
    private String fromName;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendWelcomeEmail(Member member) {
        if (member.getEmail() == null || member.getEmail().isBlank()) return;
        if (!isConfigured()) {
            log.info("Gmail SMTP is not configured; skipping welcome email for member {}", member.getEmployeeId());
            return;
        }

        String name = member.getFullName() == null || member.getFullName().isBlank() ? "Member" : member.getFullName();
        String text = "Dear " + name + ",\n\n"
                + "Welcome to Workers Committee! Your account has been created successfully.\n\n"
                + "Employee ID: " + member.getEmployeeId() + "\n"
                + "You can sign in to the Workers Committee portal using your Employee ID and password.\n\n"
                + "Warm regards,\nWorkers Committee";

        try {
            mailSender.send(buildMessage(member.getEmail(), "Welcome to Workers Committee", text));
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            log.warn("Could not send welcome email for member {}", member.getEmployeeId(), e);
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
            mailSender.send(buildMessage(member.getEmail(), "Workers Committee password reset code", text));
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            log.warn("Could not send a password reset email for member {}", member.getEmployeeId(), e);
            throw new IllegalStateException("Could not send the password reset email. Try again later.");
        }
    }

    public void sendBirthdayWish(Member member) {
        if (member.getEmail() == null || member.getEmail().isBlank()) return;
        if (!isConfigured()) {
            throw new IllegalStateException("Gmail SMTP is not configured for birthday email.");
        }

        String name = member.getFullName() == null || member.getFullName().isBlank() ? "Member" : member.getFullName();
        String text = "Dear " + name + ",\n\n"
                + "Happy Birthday!\n\n"
                + "On behalf of everyone at Workers Committee, we wish you a very happy birthday, "
                + "good health, happiness, and a wonderful year ahead.\n\n"
                + "Warm wishes,\nWorkers Committee";

        try {
            mailSender.send(buildMessage(member.getEmail(), "Happy Birthday from Workers Committee", text));
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            log.warn("Could not send birthday email for member {}", member.getEmployeeId(), e);
            throw new IllegalStateException("Could not send the birthday email.");
        }
    }

    private MimeMessage buildMessage(String to, String subject, String text) throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
        helper.setFrom(fromEmail, fromName == null || fromName.isBlank() ? "Workers Committee" : fromName.trim());
        helper.setReplyTo(fromEmail);
        helper.setTo(to.trim());
        helper.setSubject(subject);
        helper.setText(text, false);
        return message;
    }

    private boolean isConfigured() {
        return fromEmail != null && !fromEmail.isBlank();
    }
}
