package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.PollCreateRequestDto;
import com.workerscommittee.committee_backend.dto.PollOptionResponseDto;
import com.workerscommittee.committee_backend.dto.PollResponseDto;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.entity.Poll;
import com.workerscommittee.committee_backend.entity.PollOption;
import com.workerscommittee.committee_backend.entity.Vote;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import com.workerscommittee.committee_backend.repository.PollOptionRepository;
import com.workerscommittee.committee_backend.repository.PollRepository;
import com.workerscommittee.committee_backend.repository.VoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PollServiceImpl implements PollService {

    private final PollRepository pollRepository;
    private final PollOptionRepository pollOptionRepository;
    private final VoteRepository voteRepository;
    private final MemberRepository memberRepository;

    @Override
    @Transactional
    public PollResponseDto createPoll(PollCreateRequestDto requestDto, String employeeId) {
        Member adminMember = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        // 1. Create and save the main Poll
        Poll poll = Poll.builder()
                .question(requestDto.getQuestion())
                .isActive(true)
                .createdBy(adminMember)
                .build();
        poll = pollRepository.save(poll);

        // 2. Create and save all the Options linked to this Poll
        for (String optionText : requestDto.getOptions()) {
            PollOption option = PollOption.builder()
                    .optionText(optionText)
                    .poll(poll)
                    .build();
            option = pollOptionRepository.save(option);
            poll.getOptions().add(option);
        }

        // Refetch to get the fully populated poll with options
        return mapToDto(poll, adminMember.getId());
    }

    @Override
    public List<PollResponseDto> getActivePolls(String employeeId) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        return pollRepository.findByIsActiveTrueOrderByCreatedAtDesc().stream()
                .map(poll -> mapToDto(poll, member.getId()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void castVote(Long pollId, Long optionId, String employeeId) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new RuntimeException("Poll not found"));

        if (!poll.isActive()) {
            throw new RuntimeException("This poll is closed.");
        }

        PollOption option = pollOptionRepository.findById(optionId)
                .orElseThrow(() -> new RuntimeException("Option not found"));

        // SECURITY CHECK: Ensure they haven't voted already!
        if (voteRepository.existsByPollIdAndMemberId(poll.getId(), member.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You have already voted on this poll.");
        }

        Vote vote = Vote.builder()
                .poll(poll)
                .option(option)
                .member(member)
                .build();

        voteRepository.save(vote);
    }

    private PollResponseDto mapToDto(Poll poll, Long currentMemberId) {
        PollResponseDto dto = new PollResponseDto();
        dto.setId(poll.getId());
        dto.setQuestion(poll.getQuestion());
        dto.setActive(poll.isActive());

        // Map options and dynamically count the votes for each
        List<PollOptionResponseDto> optionDtos = poll.getOptions().stream().map(option -> {
            PollOptionResponseDto optDto = new PollOptionResponseDto();
            optDto.setId(option.getId());
            optDto.setOptionText(option.getOptionText());
            optDto.setVoteCount(voteRepository.countByOptionId(option.getId()));
            return optDto;
        }).collect(Collectors.toList());

        dto.setOptions(optionDtos);

        // Check if the current user has already voted on this specific poll
        boolean hasVoted = voteRepository.existsByPollIdAndMemberId(poll.getId(), currentMemberId);
        dto.setHasVoted(hasVoted);

        return dto;
    }
}