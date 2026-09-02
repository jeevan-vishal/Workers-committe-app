package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.TransactionRequestDto;
import com.workerscommittee.committee_backend.dto.TransactionResponseDto;
import com.workerscommittee.committee_backend.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/finance")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    // POST: http://localhost:8080/api/finance
    @PostMapping
    public ResponseEntity<TransactionResponseDto> addTransaction(@RequestBody TransactionRequestDto requestDto) {

        // MAGIC HAPPENS HERE: Get the logged-in user's Employee ID straight from the JWT context!
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        TransactionResponseDto response = transactionService.addTransaction(requestDto, loggedInEmployeeId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/finance
    @GetMapping
    public ResponseEntity<List<TransactionResponseDto>> getAllTransactions() {
        return ResponseEntity.ok(transactionService.getAllTransactions());
    }
}