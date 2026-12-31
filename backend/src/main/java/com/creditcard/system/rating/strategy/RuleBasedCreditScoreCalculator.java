package com.creditcard.system.rating.strategy;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

@Component
public class RuleBasedCreditScoreCalculator implements CreditScoreCalculator {

    private static final BigDecimal HIGH_SALARY_THRESHOLD = new BigDecimal("200000.00");
    private static final BigDecimal STANDARD_SALARY_THRESHOLD = new BigDecimal("50000.00");

    @Override
    public int calculate(BigDecimal annualSalary, int existingCreditCardCount) {
        Objects.requireNonNull(annualSalary, "Annual salary is required");
        if (annualSalary.signum() <= 0) {
            throw new IllegalArgumentException("Annual salary must be greater than zero");
        }
        if (existingCreditCardCount < 0) {
            throw new IllegalArgumentException("Existing credit card count cannot be negative");
        }

        // The hackathon scoring priority gives the existing-card rule precedence.
        if (existingCreditCardCount >= 2) {
            return 300;
        }
        if (annualSalary.compareTo(HIGH_SALARY_THRESHOLD) > 0) {
            return 500;
        }
        if (annualSalary.compareTo(STANDARD_SALARY_THRESHOLD) >= 0) {
            return 150;
        }
        return 50;
    }
}
