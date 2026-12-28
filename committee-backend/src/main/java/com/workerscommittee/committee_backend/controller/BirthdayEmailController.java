package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.service.BirthdayEmailScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/birthday-emails")
@RequiredArgsConstructor
public class BirthdayEmailController {

    private final BirthdayEmailScheduler birthdayEmailScheduler;

    @PostMapping("/send-today")
    public Map<String, Integer> sendToday() {
        return birthdayEmailScheduler.sendBirthdayEmailsNow();
    }
}