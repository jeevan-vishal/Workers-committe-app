package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.TransactionRequestDto;
import com.workerscommittee.committee_backend.dto.TransactionResponseDto;
import java.util.List;

public interface TransactionService {
    TransactionResponseDto addTransaction(TransactionRequestDto requestDto, String employeeId);
    List<TransactionResponseDto> getAllTransactions();
}