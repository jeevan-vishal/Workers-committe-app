package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.UpcomingEventResponseDto;
import java.util.List;

public interface EventService {
    List<UpcomingEventResponseDto> getUpcomingEvents();
}