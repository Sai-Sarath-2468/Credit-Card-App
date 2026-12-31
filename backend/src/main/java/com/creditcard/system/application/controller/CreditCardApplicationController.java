package com.creditcard.system.application.controller;

import com.creditcard.system.application.dto.ApplicationRequest;
import com.creditcard.system.application.dto.ApplicationResponse;
import com.creditcard.system.application.dto.ApplicationStatusHistoryResponse;
import com.creditcard.system.application.dto.ApplicationStatusRequest;
import com.creditcard.system.application.service.CreditCardApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class CreditCardApplicationController {

    private final CreditCardApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApplicationResponse> submit(
            @Valid @RequestBody ApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.submit(request));
    }

    @GetMapping("/{applicationId}")
    public ApplicationResponse getById(@PathVariable @Positive Long applicationId) {
        return applicationService.getById(applicationId);
    }

    @GetMapping("/customer/{customerId}")
    public List<ApplicationResponse> getForCustomer(@PathVariable @Positive Long customerId) {
        return applicationService.getForCustomer(customerId);
    }

    @PatchMapping("/{applicationId}/status")
    public ApplicationResponse updateStatus(
            @PathVariable @Positive Long applicationId,
            @Valid @RequestBody ApplicationStatusRequest request) {
        return applicationService.updateStatus(applicationId, request);
    }

    @GetMapping("/{applicationId}/history")
    public List<ApplicationStatusHistoryResponse> getHistory(
            @PathVariable @Positive Long applicationId) {
        return applicationService.getHistory(applicationId);
    }
}
