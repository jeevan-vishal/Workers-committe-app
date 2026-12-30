package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.Member;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmailServiceTest {

    private static class CapturingMailSender extends JavaMailSenderImpl {
        final List<MimeMessage> sent = new ArrayList<>();

        @Override
        public void send(MimeMessage... mimeMessages) {
            sent.addAll(List.of(mimeMessages));
        }
    }

    private EmailService newService(CapturingMailSender sender) throws Exception {
        EmailService service = new EmailService(sender);
        setField(service, "fromEmail", "committee@example.com");
        setField(service, "fromName", "Workers Committee");
        return service;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private void assertFromWorkersCommittee(MimeMessage message) throws Exception {
        message.saveChanges();
        InternetAddress from = (InternetAddress) message.getFrom()[0];
        assertEquals("Workers Committee", from.getPersonal());
        assertEquals("committee@example.com", from.getAddress());
        assertFalse(message.getSubject().toLowerCase().contains("supabase"));
        assertFalse(message.getContent().toString().toLowerCase().contains("supabase"));
    }

    @Test
    void allEmailsUseWorkersCommitteeSenderNameOnly() throws Exception {
        CapturingMailSender sender = new CapturingMailSender();
        EmailService service = newService(sender);

        Member member = Member.builder()
                .employeeId("EMP100")
                .fullName("Test Member")
                .email("member@example.com")
                .passwordHash("x")
                .build();

        service.sendWelcomeEmail(member);
        service.sendPasswordResetCode(member, "123456");
        service.sendBirthdayWish(member);

        assertEquals(3, sender.sent.size());
        assertFromWorkersCommittee(sender.sent.get(0));
        assertFromWorkersCommittee(sender.sent.get(1));
        assertFromWorkersCommittee(sender.sent.get(2));
        assertEquals("Happy Birthday from Workers Committee", sender.sent.get(2).getSubject());
        assertTrue(sender.sent.get(2).getContent().toString().contains("Workers Committee"));
    }
}
