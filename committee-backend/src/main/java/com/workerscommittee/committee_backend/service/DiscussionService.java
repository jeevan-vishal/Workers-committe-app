package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.DiscussionCreateRequestDto;
import com.workerscommittee.committee_backend.dto.DiscussionMessageRequestDto;
import com.workerscommittee.committee_backend.dto.DiscussionResponseDto;

import java.util.List;

public interface DiscussionService {
    DiscussionResponseDto createDiscussion(DiscussionCreateRequestDto requestDto, String employeeId);
    List<DiscussionResponseDto> getActiveDiscussions();
    DiscussionResponseDto addMessage(Long discussionId, DiscussionMessageRequestDto requestDto, String employeeId);
    DiscussionResponseDto updateDiscussion(Long discussionId, DiscussionCreateRequestDto requestDto, String employeeId);
    void deleteDiscussion(Long discussionId, String employeeId);
    DiscussionResponseDto updateMessage(Long discussionId, Long messageId, DiscussionMessageRequestDto requestDto, String employeeId);
    void deleteMessage(Long discussionId, Long messageId, String employeeId);
}