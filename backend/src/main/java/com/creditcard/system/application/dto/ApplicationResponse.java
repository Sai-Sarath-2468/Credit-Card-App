package com.creditcard.system.application.dto;

import com.creditcard.system.application.entity.ApplicationStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class ApplicationResponse {

    private Long applicationId;
    private Long customerId;
    private String occupation;
    private String designation;
    private String companyName;
    private BigDecimal annualSalary;
    private int existingCreditCardCount;
    private ApplicationStatus status;
    private LocalDateTime submittedAt;
}
