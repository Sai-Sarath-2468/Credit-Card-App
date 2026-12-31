package com.creditcard.system.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ApplicationRequest {

    @NotNull(message = "Customer ID is required")
    @Positive(message = "Customer ID must be positive")
    private Long customerId;

    @NotBlank(message = "Occupation is required")
    @Size(max = 80)
    private String occupation;

    @NotBlank(message = "Designation is required")
    @Size(max = 80)
    private String designation;

    @NotBlank(message = "Company name is required")
    @Size(max = 120)
    private String companyName;

    @NotNull(message = "Annual salary is required")
    @DecimalMin(value = "0.01", message = "Annual salary must be greater than zero")
    @Digits(integer = 12, fraction = 2, message = "Annual salary may have up to 2 decimal places")
    private BigDecimal annualSalary;

    @NotNull(message = "Existing credit card count is required")
    @Min(value = 0, message = "Existing credit card count cannot be negative")
    private Integer existingCreditCardCount;
}
