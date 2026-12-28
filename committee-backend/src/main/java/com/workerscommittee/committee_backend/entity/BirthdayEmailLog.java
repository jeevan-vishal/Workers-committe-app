package com.workerscommittee.committee_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "birthday_email_logs", uniqueConstraints = {
        @UniqueConstraint(name = "uk_birthday_email_member_date", columnNames = {"member_id", "birthday_date"})
})
@Getter
@NoArgsConstructor
public class BirthdayEmailLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "birthday_date", nullable = false)
    private LocalDate birthdayDate;

    @Column(name = "sent_at", nullable = false)
    private LocalDateTime sentAt;

    public BirthdayEmailLog(Long memberId, LocalDate birthdayDate, LocalDateTime sentAt) {
        this.memberId = memberId;
        this.birthdayDate = birthdayDate;
        this.sentAt = sentAt;
    }
}