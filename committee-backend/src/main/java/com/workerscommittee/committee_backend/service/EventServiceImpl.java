package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.UpcomingEventResponseDto;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {

    private final MemberRepository memberRepository;
    private static final int DAYS_LOOKAHEAD = 30; // Find events in the next 30 days

    @Override
    public List<UpcomingEventResponseDto> getUpcomingEvents() {
        List<UpcomingEventResponseDto> upcomingEvents = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // 1. Process Birthdays
        List<Member> membersWithDob = memberRepository.findByDateOfBirthIsNotNull();
        for (Member member : membersWithDob) {
            UpcomingEventResponseDto dto = calculateNextOccurrence(member, member.getDateOfBirth(), "BIRTHDAY", today);
            if (dto != null && dto.getDaysUntil() <= DAYS_LOOKAHEAD) {
                upcomingEvents.add(dto);
            }
        }

        // 2. Process Anniversaries
        List<Member> membersWithAnniversary = memberRepository.findByWeddingAnniversaryIsNotNull();
        for (Member member : membersWithAnniversary) {
            UpcomingEventResponseDto dto = calculateNextOccurrence(member, member.getWeddingAnniversary(), "ANNIVERSARY", today);
            if (dto != null && dto.getDaysUntil() <= DAYS_LOOKAHEAD) {
                upcomingEvents.add(dto);
            }
        }

        // 3. Sort the combined list so the most immediate events are at the top
        upcomingEvents.sort(Comparator.comparing(UpcomingEventResponseDto::getDaysUntil));

        return upcomingEvents;
    }

    private UpcomingEventResponseDto calculateNextOccurrence(Member member, LocalDate eventDate, String eventType, LocalDate today) {
        // Shift the event to the current year
        LocalDate nextOccurrence = eventDate.withYear(today.getYear());

        // If the date has already passed this year, shift it to next year
        if (nextOccurrence.isBefore(today)) {
            nextOccurrence = nextOccurrence.plusYears(1);
        }

        long daysUntil = ChronoUnit.DAYS.between(today, nextOccurrence);

        UpcomingEventResponseDto dto = new UpcomingEventResponseDto();
        dto.setEmployeeId(member.getEmployeeId());
        dto.setFullName(member.getFullName());
        dto.setEventType(eventType);
        dto.setOriginalDate(eventDate);
        dto.setNextOccurrence(nextOccurrence);
        dto.setDaysUntil(daysUntil);
        return dto;
    }
}