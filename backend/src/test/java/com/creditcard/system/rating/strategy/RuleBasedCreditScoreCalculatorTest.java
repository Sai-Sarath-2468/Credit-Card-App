package com.creditcard.system.rating.strategy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RuleBasedCreditScoreCalculatorTest {

    private final RuleBasedCreditScoreCalculator calculator = new RuleBasedCreditScoreCalculator();

    @Test
    void twoOrMoreExistingCardsTakePriorityOverEverySalaryTier() {
        assertEquals(300, calculator.calculate(new BigDecimal("250000.00"), 2));
        assertEquals(300, calculator.calculate(new BigDecimal("100000.00"), 4));
    }

    @Test
    void salaryAboveTwoHundredThousandScoresFiveHundredWhenCardCountIsBelowTwo() {
        assertEquals(500, calculator.calculate(new BigDecimal("200000.01"), 0));
        assertEquals(500, calculator.calculate(new BigDecimal("500000.00"), 1));
    }

    @Test
    void salaryFromFiftyThousandThroughTwoHundredThousandScoresOneHundredFifty() {
        assertEquals(150, calculator.calculate(new BigDecimal("50000.00"), 0));
        assertEquals(150, calculator.calculate(new BigDecimal("200000.00"), 1));
    }

    @Test
    void salaryBelowFiftyThousandScoresFiftyWhenCardCountIsBelowTwo() {
        assertEquals(50, calculator.calculate(new BigDecimal("49999.99"), 0));
        assertEquals(50, calculator.calculate(new BigDecimal("0.01"), 1));
    }

    @Test
    void rejectsInvalidSalaryAndCardCount() {
        assertThrows(NullPointerException.class, () -> calculator.calculate(null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(BigDecimal.ZERO, 0));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(BigDecimal.ONE, -1));
    }
}
