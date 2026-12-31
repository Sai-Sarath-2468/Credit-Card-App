package com.creditcard.system.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@Email @NotBlank String email, @NotBlank @Size(max = 72) String password) {
    @Override public String toString() { return "LoginRequest[redacted]"; }
}
