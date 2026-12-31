package com.creditcard.system.card.service;

import com.creditcard.system.card.repository.CreditCardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class CardNumberGenerator {
	private final CreditCardRepository repository;
	private final SecureRandom random = new SecureRandom();

	public String generate() {
		for (int attempt = 0; attempt < 10; attempt++) {
			// Local simulation only. No payment network routing data.
			String number = String.format(Locale.ROOT, "0000%012d", random.nextLong(1_000_000_000_000L));
			if (!repository.existsByCardNumber(number)) {
				return number;
			}
		}
		throw new IllegalStateException("Unable to allocate a unique simulated number");
	}
}
