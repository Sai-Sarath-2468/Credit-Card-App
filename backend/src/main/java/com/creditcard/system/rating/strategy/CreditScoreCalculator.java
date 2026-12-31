package com.creditcard.system.rating.strategy;

import java.math.BigDecimal;

public interface CreditScoreCalculator {

    int calculate(BigDecimal annualSalary, int existingCreditCardCount);
}
