package com.creditcard.system.customer.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RegistrationRequest(
        @NotNull @Valid CustomerRequest customer,
        @NotBlank @Size(min = 12, max = 72) String password,
        @NotBlank @Size(max = 80) String occupation,
        @NotBlank @Size(max = 80) String designation,
        @NotBlank @Size(max = 120) String companyName,
        @NotNull @DecimalMin("0.01") BigDecimal annualSalary,
        @jakarta.validation.constraints.PositiveOrZero int existingCreditCardCount) {
    @Override public String toString() { return "RegistrationRequest[redacted]"; }
}
