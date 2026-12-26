package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.DiscussionCreateRequestDto;
import com.workerscommittee.committee_backend.dto.DiscussionMessageRequestDto;
import com.workerscommittee.committee_backend.dto.DiscussionMessageResponseDto;
import com.workerscommittee.committee_backend.dto.DiscussionResponseDto;
import com.workerscommittee.committee_backend.entity.Discussion;
import com.workerscommittee.committee_backend.entity.DiscussionMessage;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.DiscussionMessageRepository;
import com.workerscommittee.committee_backend.repository.DiscussionRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DiscussionServiceImpl implements DiscussionService {

    private final DiscussionRepository discussionRepository;
    private final DiscussionMessageRepository discussionMessageRepository;
    private final MemberRepository memberRepository;

    @Override
    @Transactional
    public DiscussionResponseDto createDiscussion(DiscussionCreateRequestDto requestDto, String employeeId) {
        Member author = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Discussion discussion = Discussion.builder()
                .title(requestDto.getTitle().trim())
                .content(requestDto.getContent() != null ? requestDto.getContent().trim() : "")
                .isActive(true)
                .createdBy(author)
                .build();
        discussion = discussionRepository.save(discussion);
        return mapToDto(discussion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiscussionResponseDto> getActiveDiscussions() {
        return discussionRepository.findByIsActiveTrueOrderByCreatedAtDesc().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DiscussionResponseDto addMessage(Long discussionId, DiscussionMessageRequestDto requestDto, String employeeId) {
        Member author = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Discussion discussion = discussionRepository.findById(discussionId)
                .orElseThrow(() -> new RuntimeException("Discussion not found"));

        if (!discussion.isActive()) {
            throw new RuntimeException("This discussion is closed.");
        }

        DiscussionMessage message = DiscussionMessage.builder()
                .content(requestDto.getContent().trim())
                .member(author)
                .discussion(discussion)
                .build();
        discussionMessageRepository.save(message);

        return mapToDto(discussionRepository.findById(discussionId).orElse(discussion));
    }

    @Override
    @Transactional
    public DiscussionResponseDto updateDiscussion(Long discussionId, DiscussionCreateRequestDto requestDto, String employeeId) {
        Discussion discussion = discussionRepository.findById(discussionId)
                .orElseThrow(() -> new RuntimeException("Discussion not found"));

        if (!discussion.getCreatedBy().getEmployeeId().equals(employeeId)) {
            throw new RuntimeException("You can only edit your own discussion.");
        }

        if (requestDto.getTitle() != null && !requestDto.getTitle().trim().isEmpty()) {
            discussion.setTitle(requestDto.getTitle().trim());
        }
        if (requestDto.getContent() != null) {
            discussion.setContent(requestDto.getContent().trim());
        }
        discussionRepository.save(discussion);
        return mapToDto(discussion);
    }

    @Override
    @Transactional
    public void deleteDiscussion(Long discussionId, String employeeId) {
        Discussion discussion = discussionRepository.findById(discussionId)
                .orElseThrow(() -> new RuntimeException("Discussion not found"));

        if (!discussion.getCreatedBy().getEmployeeId().equals(employeeId)) {
            throw new RuntimeException("You can only delete your own discussion.");
        }

        discussionMessageRepository.deleteAll(
                discussionMessageRepository.findByDiscussionIdOrderByCreatedAtAsc(discussionId));
        discussionRepository.delete(discussion);
    }

    @Override
    @Transactional
    public DiscussionResponseDto updateMessage(Long discussionId, Long messageId, DiscussionMessageRequestDto requestDto, String employeeId) {
        DiscussionMessage message = discussionMessageRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        if (!message.getDiscussion().getId().equals(discussionId)) {
            throw new RuntimeException("Message does not belong to this discussion.");
        }
        if (!message.getMember().getEmployeeId().equals(employeeId)) {
            throw new RuntimeException("You can only edit your own messages.");
        }

        message.setContent(requestDto.getContent().trim());
        discussionMessageRepository.save(message);
        return mapToDto(message.getDiscussion());
    }

    @Override
    @Transactional
    public void deleteMessage(Long discussionId, Long messageId, String employeeId) {
        DiscussionMessage message = discussionMessageRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        if (!message.getDiscussion().getId().equals(discussionId)) {
            throw new RuntimeException("Message does not belong to this discussion.");
        }
        if (!message.getMember().getEmployeeId().equals(employeeId)) {
            throw new RuntimeException("You can only delete your own messages.");
        }

        discussionMessageRepository.delete(message);
    }

    private DiscussionResponseDto mapToDto(Discussion discussion) {
        DiscussionResponseDto dto = new DiscussionResponseDto();
        dto.setId(discussion.getId());
        dto.setTitle(discussion.getTitle());
        dto.setContent(discussion.getContent());
        dto.setCreatedAt(discussion.getCreatedAt());
        dto.setCreatedByEmployeeId(discussion.getCreatedBy().getEmployeeId());
        dto.setCreatedByName(discussion.getCreatedBy().getFullName());
        dto.setCreatedByRole(discussion.getCreatedBy().getRole() != null ? discussion.getCreatedBy().getRole().name() : null);
        dto.setCreatedByCommitteeRole(discussion.getCreatedBy().getCommitteeRole() != null
                ? discussion.getCreatedBy().getCommitteeRole().name() : null);

        List<DiscussionMessageResponseDto> messageDtos = discussionMessageRepository
                .findByDiscussionIdOrderByCreatedAtAsc(discussion.getId()).stream()
                .map(this::mapMessageToDto)
                .collect(Collectors.toList());
        dto.setMessages(messageDtos);
        return dto;
    }

    private DiscussionMessageResponseDto mapMessageToDto(DiscussionMessage message) {
        DiscussionMessageResponseDto dto = new DiscussionMessageResponseDto();
        dto.setId(message.getId());
        dto.setContent(message.getContent());
        dto.setCreatedAt(message.getCreatedAt());
        dto.setAuthorEmployeeId(message.getMember().getEmployeeId());
        dto.setAuthorName(message.getMember().getFullName());
        dto.setAuthorRole(message.getMember().getRole() != null ? message.getMember().getRole().name() : null);
        dto.setAuthorCommitteeRole(message.getMember().getCommitteeRole() != null
                ? message.getMember().getCommitteeRole().name() : null);
        return dto;
    }
}