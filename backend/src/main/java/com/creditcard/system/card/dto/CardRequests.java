package com.creditcard.system.card.dto;

import com.creditcard.system.card.enums.CardType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

import static com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY;

public final class CardRequests {
	private CardRequests() {}

	public record Pin(@JsonProperty(access = WRITE_ONLY) @NotNull @Pattern(regexp = "[0-9]{6}") String currentPin,
			@JsonProperty(access = WRITE_ONLY) @NotNull @Pattern(regexp = "[0-9]{6}") String newPin) {
		@Override
		public String toString() {
			return "Pin[redacted]";
		}
	}

	public record Controls(@NotNull Boolean ecommerce, @NotNull Boolean pos, @NotNull Boolean atm) {}

	public record Increase(@NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount) {}

	public record Upgrade(@NotNull CardType type) {}
}
