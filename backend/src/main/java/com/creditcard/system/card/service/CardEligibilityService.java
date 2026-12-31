package com.creditcard.system.card.service;

import com.creditcard.system.card.enums.CardType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;

@Service
public class CardEligibilityService {

	public enum Outcome { ELIGIBLE, ACCEPTANCE_REQUIRED, ADDITIONAL_DOCUMENTS_REQUIRED }

	public record Decision(Outcome outcome, CardType type, BigDecimal limit) {}

	public Decision assess(int score, CardType requested) {
		Objects.requireNonNull(requested, "Requested card type is required");
		return switch (score) {
			case 500 -> offer(requested, CardType.PLATINUM, 40000);
			case 300 -> offer(requested, CardType.GOLD, 20000);
			case 150 -> offer(requested, CardType.VISA, 10000);
			case 50 -> new Decision(Outcome.ADDITIONAL_DOCUMENTS_REQUIRED, null, null);
			default -> throw new IllegalArgumentException("Unsupported credit score");
		};
	}

	private Decision offer(CardType requested, CardType eligible, int limit) {
		Outcome outcome = requested == eligible ? Outcome.ELIGIBLE : Outcome.ACCEPTANCE_REQUIRED;
		return new Decision(outcome, eligible, BigDecimal.valueOf(limit));
	}
}
