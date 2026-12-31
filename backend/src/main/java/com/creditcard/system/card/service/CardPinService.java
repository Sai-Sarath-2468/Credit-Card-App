package com.creditcard.system.card.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class CardPinService {
	private final SecureRandom random = new SecureRandom();
	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
	private final String pepper;

	public CardPinService(@Value("${card.pin.pepper:}") String pepper) {
		this.pepper = pepper;
	}

	public String temporaryPin() {
		return String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
	}

	public String hash(String pin) {
		return encoder.encode(protectedInput(pin));
	}

	public boolean matches(String pin, String hash) {
		return encoder.matches(protectedInput(pin), hash);
	}

	private String protectedInput(String pin) {
		if (pin == null || !pin.matches("[0-9]{6}")) {
			throw new IllegalArgumentException("PIN must contain six digits");
		}
		// Bound the input to stay below bcrypt's 72-byte limit.
		if (!pepper.matches("[!-~]{32,64}")) {
			throw new IllegalStateException("Card PIN pepper is missing or invalid");
		}
		return pin + pepper;
	}
}
