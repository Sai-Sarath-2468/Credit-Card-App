package com.creditcard.system.card.dto;

import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.enums.CardType;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CardDtoTest {
	@Test
	void exposesOnlyMaskedNumberAndNoPin() {
		var mapper = JsonMapper.builder().build();
		var card = new CreditCard("customer-id", "private-app", "0000000000004567", CardType.VISA,
				BigDecimal.TEN, "private-hash", LocalDate.now().plusYears(1));
		assertThat(mapper.writeValueAsString(CardView.from(card))).contains("**** **** **** 4567")
				.doesNotContain("000000", "private", "customer-id");
		var pin = new CardRequests.Pin("123456", "567890");
		assertThat(mapper.writeValueAsString(pin) + pin).doesNotContain("123456", "567890");
	}

	@Test
	void rejectsInvalidRequests() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var validator = factory.getValidator();
			assertThat(validator.validate(new CardRequests.Pin("1234", "abcdef"))).hasSize(2);
			assertThat(validator.validate(new CardRequests.Controls(true, null, false))).hasSize(1);
			assertThat(validator.validate(new CardRequests.Increase(BigDecimal.ZERO))).hasSize(1);
			assertThat(validator.validate(new CardRequests.Upgrade(null))).hasSize(1);
		}
	}
}
