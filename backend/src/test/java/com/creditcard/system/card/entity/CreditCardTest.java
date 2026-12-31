package com.creditcard.system.card.entity;

import com.creditcard.system.card.enums.CardStatus;
import com.creditcard.system.card.enums.CardType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.dialect.PostgreSQLDialect;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CreditCardTest {

	private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
	private static final Validator VALIDATOR = FACTORY.getValidator();
	private static final String NUMBER = "0000000000000001";
	private static final String HASH = "synthetic-hash-placeholder-for-testing";

	@AfterAll
	static void closeValidatorFactory() {
		FACTORY.close();
	}

	private CreditCard sampleCard() {
		return new CreditCard("owner", java.util.UUID.randomUUID().toString(), NUMBER, CardType.GOLD, new BigDecimal("20000.00"),
				HASH, LocalDate.now().plusYears(3));
	}

	@Test
	void hibernateBuildsThePostgresMappingWithoutConnectingToADatabase() {
		try (var registry = new StandardServiceRegistryBuilder()
				.applySetting(JdbcSettings.ALLOW_METADATA_ON_BOOT, false)
				.applySetting(JdbcSettings.DIALECT, PostgreSQLDialect.class.getName())
				.build()) {
			var metadata = new MetadataSources(registry).addAnnotatedClass(CreditCard.class).buildMetadata();
			var mapping = metadata.getEntityBinding(CreditCard.class.getName());

			assertThat(mapping.getTable().getName()).isEqualTo("credit_cards");
			assertThat(mapping.isVersioned()).isTrue();
			assertThat(mapping.getProperty("cardNumber").getColumns().getFirst().isUnique()).isTrue();
			assertThat(mapping.getProperty("pinHash").isOptional()).isFalse();
		}
	}

	@Test
	void newCardAwaitsActivationWithAllChannelsDisabled() {
		CreditCard card = sampleCard();

		assertThat(VALIDATOR.validate(card)).isEmpty();
		assertThat(card.getCardType()).isEqualTo(CardType.GOLD);
		assertThat(card.getCreditLimit()).isEqualByComparingTo("20000.00");
		assertThat(card.getStatus()).isEqualTo(CardStatus.PENDING_ACTIVATION);
		assertThat(card.isEcommerceEnabled()).isFalse();
		assertThat(card.isPosEnabled()).isFalse();
		assertThat(card.isAtmEnabled()).isFalse();
		assertThat(card.getFailedPinAttempts()).isZero();
	}

	@Test
	void rejectsMalformedNumberShortPinValueAndMissingFields() {
		CreditCard card = new CreditCard("owner", "app", "000000000000000X", null, null, "1234", null);

		assertThat(VALIDATOR.validate(card))
				.extracting(violation -> violation.getPropertyPath().toString())
				.containsExactlyInAnyOrder("cardNumber", "cardType", "creditLimit", "pinHash", "expiryDate");
	}

	@ParameterizedTest
	@ValueSource(strings = {"0", "-1", "10.001", "10000000000"})
	void rejectsLimitsOutsideThePositiveDecimalRange(String amount) {
		assertThat(VALIDATOR.validateValue(CreditCard.class, "creditLimit", new BigDecimal(amount)))
				.isNotEmpty();
	}

	@Test
	void jsonAndDefaultStringRepresentationOmitSensitiveFields() {
		CreditCard card = sampleCard();
		String json = JsonMapper.builder().build().writeValueAsString(card);

		assertThat(json).contains("GOLD").doesNotContain("cardNumber", "pinHash", NUMBER, HASH);
		assertThat(card.toString()).doesNotContain(NUMBER, HASH);
	}
}
