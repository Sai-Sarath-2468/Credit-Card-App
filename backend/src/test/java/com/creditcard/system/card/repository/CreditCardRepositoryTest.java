package com.creditcard.system.card.repository;

import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.enums.CardStatus;
import com.creditcard.system.card.enums.CardType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// H2 includes the conflicting card number in its duplicate-key warning.
@DataJpaTest(showSql = false, properties = "logging.level.org.hibernate.orm.jdbc.error=OFF")
class CreditCardRepositoryTest {

	private static final String NUMBER = "0000000000000001";

	@Autowired
	private CreditCardRepository repository;

	@Autowired
	private EntityManager entityManager;

	private CreditCard sampleCard() {
		return new CreditCard("owner", java.util.UUID.randomUUID().toString(), NUMBER, CardType.GOLD, new BigDecimal("20000.00"),
				"synthetic-hash-placeholder-for-testing", LocalDate.now().plusYears(3));
	}

	@Test
	void savesAndReloadsCardFromDatabase() {
		CreditCard saved = repository.saveAndFlush(sampleCard());
		entityManager.clear();

		CreditCard loaded = repository.findById(saved.getId()).orElseThrow();

		assertThat(loaded.getCardType()).isEqualTo(CardType.GOLD);
		assertThat(loaded.getStatus()).isEqualTo(CardStatus.PENDING_ACTIVATION);
		assertThat(loaded.getCreditLimit()).isEqualByComparingTo("20000.00");
		assertThat(loaded.getIssuedAt()).isNotNull();
	}

	@Test
	void checksTheExactCardNumber() {
		repository.saveAndFlush(sampleCard());

		assertThat(repository.existsByCardNumber(NUMBER)).isTrue();
		assertThat(repository.existsByCardNumber("0000000000000002")).isFalse();
	}

	@Test
	void sameApplicationCannotIssueAnotherNumber() {
		var first = repository.saveAndFlush(sampleCard());
		var duplicate = new CreditCard("owner", first.getApplicationRef(), "0000000000000002",
				CardType.GOLD, first.getCreditLimit(), "synthetic-hash-placeholder-for-testing", first.getExpiryDate());
		assertThatThrownBy(() -> repository.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseRejectsDuplicateCardNumbers() {
		repository.saveAndFlush(sampleCard());

		assertThatThrownBy(() -> repository.saveAndFlush(sampleCard()))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
