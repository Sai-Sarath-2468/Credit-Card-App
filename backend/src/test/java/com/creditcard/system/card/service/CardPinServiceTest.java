package com.creditcard.system.card.service;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class CardPinServiceTest {
	private final CardPinService pins = new CardPinService(UUID.randomUUID().toString());

	@Test
	void hashesAreSaltedAndBoundToPinAndPepper() {
		String pin = pins.temporaryPin();
		assertThat(pin).matches("[0-9]{6}");
		String hash = pins.hash(pin);
		assertThat(hash).isNotEqualTo(pin).isNotEqualTo(pins.hash(pin));
		assertThat(pins.matches(pin, hash)).isTrue();
		assertThat(pins.matches(pin.equals("000000") ? "111111" : "000000", hash)).isFalse();
		assertThat(new CardPinService(UUID.randomUUID().toString()).matches(pin, hash)).isFalse();
	}

	@Test
	void rejectsInvalidPinOrMissingSecret() {
		assertThatIllegalArgumentException().isThrownBy(() -> pins.hash("12abcd"));
		assertThatIllegalStateException().isThrownBy(() -> new CardPinService("").hash("123456"));
	}
}
