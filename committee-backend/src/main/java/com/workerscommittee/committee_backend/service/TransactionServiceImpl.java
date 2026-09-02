package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.TransactionRequestDto;
import com.workerscommittee.committee_backend.dto.TransactionResponseDto;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.entity.Transaction;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import com.workerscommittee.committee_backend.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final MemberRepository memberRepository;

    @Override
    public TransactionResponseDto addTransaction(TransactionRequestDto requestDto, String employeeId) {
        // Find the member using the ID extracted from the JWT Token
        Member adminMember = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Transaction transaction = Transaction.builder()
                .title(requestDto.getTitle())
                .description(requestDto.getDescription())
                .amount(requestDto.getAmount())
                .type(requestDto.getType())
                .transactionDate(requestDto.getTransactionDate())
                .recordedBy(adminMember) // Automatically link the transaction to this admin!
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);
        return mapToDto(savedTransaction);
    }

    @Override
    public List<TransactionResponseDto> getAllTransactions() {
        return transactionRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private TransactionResponseDto mapToDto(Transaction transaction) {
        TransactionResponseDto dto = new TransactionResponseDto();
        dto.setId(transaction.getId());
        dto.setTitle(transaction.getTitle());
        dto.setDescription(transaction.getDescription());
        dto.setAmount(transaction.getAmount());
        dto.setType(transaction.getType());
        dto.setTransactionDate(transaction.getTransactionDate());
        // Fetch the full name from the related Member entity
        dto.setRecordedByEmployeeName(transaction.getRecordedBy().getFullName());
        dto.setCreatedAt(transaction.getCreatedAt());
        return dto;
    }
}