package com.creditcard.system.rating.dto;

import com.creditcard.system.rating.entity.RatingOutcome;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class CreditRatingResponse {

    private Long ratingId;
    private Long applicationId;
    private Long customerId;
    private int creditScore;
    private RatingOutcome outcome;
    private BigDecimal approvedLimit;
    private LocalDateTime calculatedAt;
}
