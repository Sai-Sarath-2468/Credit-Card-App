package com.creditcard.system.application.service;

import com.creditcard.system.application.dto.ApplicationRequest;
import com.creditcard.system.application.dto.ApplicationResponse;
import com.creditcard.system.application.dto.ApplicationStatusHistoryResponse;
import com.creditcard.system.application.dto.ApplicationStatusRequest;
import com.creditcard.system.application.entity.ApplicationStatus;
import com.creditcard.system.application.entity.ApplicationStatusHistory;
import com.creditcard.system.application.entity.CreditCardApplication;
import com.creditcard.system.application.exception.ResourceNotFoundException;
import com.creditcard.system.application.repository.ApplicationStatusHistoryRepository;
import com.creditcard.system.application.repository.CreditCardApplicationRepository;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.repository.CustomerRepository;
import com.creditcard.system.rating.service.CreditRatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CreditCardApplicationService {

    private final CreditCardApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final CustomerRepository customerRepository;
    private final CreditRatingService creditRatingService;

    @Transactional
    public ApplicationResponse submit(ApplicationRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found: " + request.getCustomerId()));

        CreditCardApplication application = new CreditCardApplication();
        application.setCustomer(customer);
        application.setOccupation(request.getOccupation());
        application.setDesignation(request.getDesignation());
        application.setCompanyName(request.getCompanyName());
        application.setAnnualSalary(request.getAnnualSalary());
        application.setExistingCreditCardCount(request.getExistingCreditCardCount());
        application.setStatus(ApplicationStatus.SUBMITTED);

        ApplicationStatusHistory initialHistory = new ApplicationStatusHistory();
        initialHistory.setStatus(ApplicationStatus.SUBMITTED);
        initialHistory.setNote("Application submitted");
        application.addStatusHistory(initialHistory);

        CreditCardApplication savedApplication = applicationRepository.save(application);
        var rating = creditRatingService.calculateForApplication(savedApplication.getApplicationId());
        return toResponse(savedApplication, rating);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getById(Long applicationId) {
        return toResponse(findApplication(applicationId));
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getByIdForCustomer(Long applicationId, Long customerId) {
        CreditCardApplication application = findApplication(applicationId);
        if (!application.getCustomer().getCustomerId().equals(customerId)) {
            throw new org.springframework.security.access.AccessDeniedException("Application access denied");
        }
        return toResponse(application, creditRatingService.getForApplication(applicationId));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getForCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer not found: " + customerId);
        }
        return applicationRepository.findByCustomerCustomerIdOrderBySubmittedAtDesc(customerId)
                .stream().map(application -> toResponse(application,
                        creditRatingService.getForApplication(application.getApplicationId()))).toList();
    }

    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, ApplicationStatusRequest request) {
        CreditCardApplication application = findApplication(applicationId);
        application.setStatus(request.getStatus());

        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setStatus(request.getStatus());
        history.setNote(request.getNote());
        application.addStatusHistory(history);

        return toResponse(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public List<ApplicationStatusHistoryResponse> getHistory(Long applicationId) {
        findApplication(applicationId);
        return historyRepository.findByApplicationApplicationIdOrderByChangedAtAsc(applicationId)
                .stream().map(this::toHistoryResponse).toList();
    }

    private CreditCardApplication findApplication(Long applicationId) {
        return applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found: " + applicationId));
    }

    private ApplicationResponse toResponse(CreditCardApplication application) {
        return toResponse(application, null);
    }

    private ApplicationResponse toResponse(
            CreditCardApplication application,
            com.creditcard.system.rating.dto.CreditRatingResponse rating) {
        return ApplicationResponse.builder()
                .applicationId(application.getApplicationId())
                .customerId(application.getCustomer().getCustomerId())
                .occupation(application.getOccupation())
                .designation(application.getDesignation())
                .companyName(application.getCompanyName())
                .annualSalary(application.getAnnualSalary())
                .existingCreditCardCount(application.getExistingCreditCardCount())
                .status(application.getStatus())
                .submittedAt(application.getSubmittedAt())
                .rating(rating)
                .build();
    }

    private ApplicationStatusHistoryResponse toHistoryResponse(ApplicationStatusHistory history) {
        return ApplicationStatusHistoryResponse.builder()
                .historyId(history.getHistoryId())
                .status(history.getStatus())
                .note(history.getNote())
                .changedAt(history.getChangedAt())
                .build();
    }
}
