package com.creditcard.system.rating.service;

import com.creditcard.system.application.entity.CreditCardApplication;
import com.creditcard.system.application.exception.ResourceNotFoundException;
import com.creditcard.system.application.repository.CreditCardApplicationRepository;
import com.creditcard.system.rating.dto.CreditRatingResponse;
import com.creditcard.system.rating.entity.CreditRatingResult;
import com.creditcard.system.rating.entity.RatingOutcome;
import com.creditcard.system.rating.repository.CreditRatingResultRepository;
import com.creditcard.system.rating.strategy.CreditScoreCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class CreditRatingService {

    private final CreditCardApplicationRepository applicationRepository;
    private final CreditRatingResultRepository ratingRepository;
    private final CreditScoreCalculator creditScoreCalculator;

    @Transactional
    public CreditRatingResponse calculateForApplication(Long applicationId) {
        CreditCardApplication application = findApplication(applicationId);
        return ratingRepository.findByApplicationApplicationId(applicationId)
                .map(this::toResponse)
                .orElseGet(() -> calculateAndSave(application));
    }

    @Transactional(readOnly = true)
    public CreditRatingResponse getForApplication(Long applicationId) {
        findApplication(applicationId);
        return ratingRepository.findByApplicationApplicationId(applicationId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Credit rating not found for application: " + applicationId));
    }

    private CreditRatingResponse calculateAndSave(CreditCardApplication application) {
        int score = creditScoreCalculator.calculate(
                application.getAnnualSalary(), application.getExistingCreditCardCount());
        CreditRatingResult result = new CreditRatingResult();
        result.setApplication(application);
        result.setCreditScore(score);
        result.setOutcome(outcomeFor(score));
        result.setApprovedLimit(limitFor(score));
        return toResponse(ratingRepository.save(result));
    }

    private RatingOutcome outcomeFor(int score) {
        return switch (score) {
            case 500 -> RatingOutcome.PLATINUM_CARD;
            case 300 -> RatingOutcome.GOLD_CARD;
            case 150 -> RatingOutcome.VISA_CARD;
            case 50 -> RatingOutcome.ADDITIONAL_DOCUMENTS_REQUIRED;
            default -> throw new IllegalStateException("Unsupported credit score: " + score);
        };
    }

    private BigDecimal limitFor(int score) {
        return switch (score) {
            case 500 -> new BigDecimal("40000.00");
            case 300 -> new BigDecimal("20000.00");
            case 150 -> new BigDecimal("10000.00");
            case 50 -> null;
            default -> throw new IllegalStateException("Unsupported credit score: " + score);
        };
    }

    private CreditCardApplication findApplication(Long applicationId) {
        return applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found: " + applicationId));
    }

    private CreditRatingResponse toResponse(CreditRatingResult result) {
        return CreditRatingResponse.builder()
                .ratingId(result.getRatingId())
                .applicationId(result.getApplication().getApplicationId())
                .customerId(result.getApplication().getCustomer().getCustomerId())
                .creditScore(result.getCreditScore())
                .outcome(result.getOutcome())
                .approvedLimit(result.getApprovedLimit())
                .calculatedAt(result.getCalculatedAt())
                .build();
    }
}
