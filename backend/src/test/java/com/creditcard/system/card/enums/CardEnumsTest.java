package com.creditcard.system.card.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CardEnumsTest {

	@Test
	void cardTypesMatchTheThreeSupportedProducts() {
		assertThat(CardType.values()).extracting(CardType::name)
				.containsExactlyInAnyOrder("VISA", "GOLD", "PLATINUM");
	}

	@Test
	void cardStatusesCoverOnlyTheIssuedCardLifecycle() {
		assertThat(CardStatus.values()).extracting(CardStatus::name)
				.containsExactlyInAnyOrder("PENDING_ACTIVATION", "ACTIVE",
						"TEMPORARILY_BLOCKED", "DEACTIVATED");
	}
}
