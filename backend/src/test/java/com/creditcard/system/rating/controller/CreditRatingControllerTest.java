package com.creditcard.system.rating.controller;

import com.creditcard.system.application.exception.ResourceNotFoundException;
import com.creditcard.system.exception.GlobalExceptionHandler;
import com.creditcard.system.rating.dto.CreditRatingResponse;
import com.creditcard.system.rating.entity.RatingOutcome;
import com.creditcard.system.rating.service.CreditRatingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class CreditRatingControllerTest {

    private CreditRatingService creditRatingService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        creditRatingService = mock(CreditRatingService.class);
        mockMvc = standaloneSetup(new CreditRatingController(creditRatingService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void calculatesRatingAndReturnsMappedDecision() throws Exception {
        when(creditRatingService.calculateForApplication(21L)).thenReturn(response(
                21L, 11L, 500, RatingOutcome.PLATINUM_CARD, new BigDecimal("40000.00")));

        mockMvc.perform(post("/api/ratings/applications/21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value(21))
                .andExpect(jsonPath("$.customerId").value(11))
                .andExpect(jsonPath("$.creditScore").value(500))
                .andExpect(jsonPath("$.outcome").value("PLATINUM_CARD"))
                .andExpect(jsonPath("$.approvedLimit").value(40000));
    }

    @Test
    void retrievesExistingRating() throws Exception {
        when(creditRatingService.getForApplication(21L)).thenReturn(response(
                21L, 11L, 50, RatingOutcome.ADDITIONAL_DOCUMENTS_REQUIRED, null));

        mockMvc.perform(get("/api/ratings/applications/21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditScore").value(50))
                .andExpect(jsonPath("$.outcome").value("ADDITIONAL_DOCUMENTS_REQUIRED"))
                .andExpect(jsonPath("$.approvedLimit").doesNotExist());
    }

    @Test
    void returnsNotFoundWhenApplicationHasNoRating() throws Exception {
        when(creditRatingService.getForApplication(21L))
                .thenThrow(new ResourceNotFoundException(
                        "Credit rating not found for application: 21"));

        mockMvc.perform(get("/api/ratings/applications/21"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Credit rating not found for application: 21"));
    }

    private CreditRatingResponse response(long applicationId, long customerId, int score,
                                          RatingOutcome outcome, BigDecimal limit) {
        return CreditRatingResponse.builder()
                .ratingId(31L).applicationId(applicationId).customerId(customerId)
                .creditScore(score).outcome(outcome).approvedLimit(limit).build();
    }
}
