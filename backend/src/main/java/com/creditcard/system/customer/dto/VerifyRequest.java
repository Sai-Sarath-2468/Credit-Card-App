package com.creditcard.system.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyRequest(@NotBlank @Size(max = 72) String password) {
    @Override public String toString() { return "VerifyRequest[redacted]"; }
}
