package com.creditcard.system.rating.service;

import com.creditcard.system.application.entity.CreditCardApplication;
import com.creditcard.system.application.exception.ResourceNotFoundException;
import com.creditcard.system.application.repository.CreditCardApplicationRepository;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.rating.entity.CreditRatingResult;
import com.creditcard.system.rating.entity.RatingOutcome;
import com.creditcard.system.rating.repository.CreditRatingResultRepository;
import com.creditcard.system.rating.strategy.CreditScoreCalculator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditRatingServiceTest {

    @Mock
    private CreditCardApplicationRepository applicationRepository;
    @Mock
    private CreditRatingResultRepository ratingRepository;
    @Mock
    private CreditScoreCalculator creditScoreCalculator;
    @InjectMocks
    private CreditRatingService creditRatingService;

    @Test
    void calculatesAndPersistsRatingForApplication() {
        CreditCardApplication application = application(21L, 11L, "85000.00", 1);
        when(applicationRepository.findById(21L)).thenReturn(Optional.of(application));
        when(ratingRepository.findByApplicationApplicationId(21L)).thenReturn(Optional.empty());
        when(creditScoreCalculator.calculate(new BigDecimal("85000.00"), 1)).thenReturn(150);
        when(ratingRepository.save(any(CreditRatingResult.class))).thenAnswer(invocation -> {
            CreditRatingResult saved = invocation.getArgument(0);
            saved.setRatingId(31L);
            saved.setCalculatedAt(LocalDateTime.of(2026, 12, 31, 12, 0));
            return saved;
        });

        var response = creditRatingService.calculateForApplication(21L);

        ArgumentCaptor<CreditRatingResult> captor = ArgumentCaptor.forClass(CreditRatingResult.class);
        verify(ratingRepository).save(captor.capture());
        assertEquals(application, captor.getValue().getApplication());
        assertEquals(150, response.getCreditScore());
        assertEquals(RatingOutcome.VISA_CARD, response.getOutcome());
        assertEquals(new BigDecimal("10000.00"), response.getApprovedLimit());
        assertEquals(11L, response.getCustomerId());
        assertEquals(21L, response.getApplicationId());
    }

    @Test
    void returnsStoredRatingWithoutRecalculating() {
        CreditRatingResult stored = rating(31L, application(21L, 11L, "85000.00", 1),
                300, RatingOutcome.GOLD_CARD, new BigDecimal("20000.00"));
        when(applicationRepository.findById(21L)).thenReturn(Optional.of(stored.getApplication()));
        when(ratingRepository.findByApplicationApplicationId(21L)).thenReturn(Optional.of(stored));

        var response = creditRatingService.calculateForApplication(21L);

        assertEquals(300, response.getCreditScore());
        assertEquals(RatingOutcome.GOLD_CARD, response.getOutcome());
        verify(creditScoreCalculator, never()).calculate(any(), org.mockito.ArgumentMatchers.anyInt());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void returnsAdditionalDocumentsOutcomeWithoutCreditLimit() {
        CreditRatingResult stored = rating(31L, application(21L, 11L, "40000.00", 0),
                50, RatingOutcome.ADDITIONAL_DOCUMENTS_REQUIRED, null);
        when(applicationRepository.findById(21L)).thenReturn(Optional.of(stored.getApplication()));
        when(ratingRepository.findByApplicationApplicationId(21L)).thenReturn(Optional.of(stored));

        var response = creditRatingService.getForApplication(21L);

        assertEquals(RatingOutcome.ADDITIONAL_DOCUMENTS_REQUIRED, response.getOutcome());
        assertNull(response.getApprovedLimit());
    }

    @Test
    void rejectsUnknownApplication() {
        when(applicationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> creditRatingService.calculateForApplication(999L));
    }

    private CreditCardApplication application(long applicationId, long customerId,
                                               String salary, int cardCount) {
        Customer customer = new Customer();
        customer.setCustomerId(customerId);
        CreditCardApplication application = new CreditCardApplication();
        application.setApplicationId(applicationId);
        application.setCustomer(customer);
        application.setAnnualSalary(new BigDecimal(salary));
        application.setExistingCreditCardCount(cardCount);
        return application;
    }

    private CreditRatingResult rating(long ratingId, CreditCardApplication application,
                                      int score, RatingOutcome outcome, BigDecimal limit) {
        CreditRatingResult result = new CreditRatingResult();
        result.setRatingId(ratingId);
        result.setApplication(application);
        result.setCreditScore(score);
        result.setOutcome(outcome);
        result.setApprovedLimit(limit);
        return result;
    }
}
