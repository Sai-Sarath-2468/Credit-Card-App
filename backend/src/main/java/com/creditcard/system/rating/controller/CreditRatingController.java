package com.creditcard.system.rating.controller;

import com.creditcard.system.rating.dto.CreditRatingResponse;
import com.creditcard.system.rating.service.CreditRatingService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/api/ratings/applications")
public class CreditRatingController {

    private final CreditRatingService creditRatingService;

    @PostMapping("/{applicationId}")
    public ResponseEntity<CreditRatingResponse> calculate(
            @PathVariable @Positive Long applicationId) {
        return ResponseEntity.ok(creditRatingService.calculateForApplication(applicationId));
    }

    @GetMapping("/{applicationId}")
    public CreditRatingResponse get(@PathVariable @Positive Long applicationId) {
        return creditRatingService.getForApplication(applicationId);
    }
}
