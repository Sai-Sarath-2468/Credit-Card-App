package com.creditcard.system.application.controller;

import com.creditcard.system.application.dto.ApplicationResponse;
import com.creditcard.system.application.dto.ApplicationStatusHistoryResponse;
import com.creditcard.system.application.dto.ApplicationStatusRequest;
import com.creditcard.system.application.dto.OfferAcceptanceResponse;
import com.creditcard.system.application.service.CreditCardApplicationService;
import com.creditcard.system.application.service.OfferAcceptanceService;
import com.creditcard.system.card.enums.CardType;
import com.creditcard.system.customer.service.CustomerPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/applications")
public class CreditCardApplicationController {
    private final CreditCardApplicationService applicationService;
    private final OfferAcceptanceService offerAcceptanceService;

    @Autowired
    public CreditCardApplicationController(CreditCardApplicationService applicationService,
                                           OfferAcceptanceService offerAcceptanceService) {
        this.applicationService = applicationService;
        this.offerAcceptanceService = offerAcceptanceService;
    }

    public CreditCardApplicationController(CreditCardApplicationService applicationService) {
        this(applicationService, null);
    }

    @GetMapping("/{applicationId}")
    public ApplicationResponse getById(@PathVariable @Positive Long applicationId,
                                       @AuthenticationPrincipal CustomerPrincipal principal) {
        return applicationService.getByIdForCustomer(applicationId, principal.customerId());
    }

    @GetMapping("/customer/{customerId}")
    public List<ApplicationResponse> getForCustomer(@PathVariable @Positive Long customerId,
                                                    @AuthenticationPrincipal CustomerPrincipal principal) {
        if (principal.customerId() != customerId) throw new org.springframework.security.access.AccessDeniedException("Customer access denied");
        return applicationService.getForCustomer(customerId);
    }

    @PatchMapping("/{applicationId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApplicationResponse updateStatus(@PathVariable @Positive Long applicationId,
                                            @Valid @RequestBody ApplicationStatusRequest request) {
        return applicationService.updateStatus(applicationId, request);
    }

    @GetMapping("/{applicationId}/history")
    public List<ApplicationStatusHistoryResponse> getHistory(@PathVariable @Positive Long applicationId,
                                                             @AuthenticationPrincipal CustomerPrincipal principal) {
        applicationService.getByIdForCustomer(applicationId, principal.customerId());
        return applicationService.getHistory(applicationId);
    }

    @PostMapping("/{applicationId}/accept-offer")
    public OfferAcceptanceResponse acceptOffer(@PathVariable @Positive Long applicationId,
                                               @Valid @RequestBody AcceptOfferRequest request,
                                               @AuthenticationPrincipal CustomerPrincipal principal) {
        return offerAcceptanceService.accept(applicationId, request.offer(), principal);
    }

    public record AcceptOfferRequest(@NotNull CardType offer) {}
}
