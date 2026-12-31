package com.creditcard.system.rating.controller;

import com.creditcard.system.rating.dto.CreditRatingResponse;
import com.creditcard.system.rating.service.CreditRatingService;
import com.creditcard.system.application.service.CreditCardApplicationService;
import com.creditcard.system.customer.service.CustomerPrincipal;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@Validated
@RequestMapping("/api/ratings/applications")
public class CreditRatingController {

    private final CreditRatingService creditRatingService;
    private final CreditCardApplicationService applicationService;

    @Autowired
    public CreditRatingController(CreditRatingService creditRatingService,
                                  CreditCardApplicationService applicationService) {
        this.creditRatingService = creditRatingService;
        this.applicationService = applicationService;
    }

    public CreditRatingController(CreditRatingService creditRatingService) {
        this(creditRatingService, null);
    }

    @PostMapping("/{applicationId}")
    public ResponseEntity<CreditRatingResponse> calculate(
            @PathVariable @Positive Long applicationId, @AuthenticationPrincipal CustomerPrincipal principal) {
        applicationService.getByIdForCustomer(applicationId, principal.customerId());
        return ResponseEntity.ok(creditRatingService.calculateForApplication(applicationId));
    }

    @GetMapping("/{applicationId}")
    public CreditRatingResponse get(@PathVariable @Positive Long applicationId,
                                    @AuthenticationPrincipal CustomerPrincipal principal) {
        applicationService.getByIdForCustomer(applicationId, principal.customerId());
        return creditRatingService.getForApplication(applicationId);
    }
}
