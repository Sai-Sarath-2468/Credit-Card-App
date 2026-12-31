package com.creditcard.system.card.service;

import com.creditcard.system.card.enums.CardType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.creditcard.system.card.service.CardEligibilityService.Outcome.*;
import static org.assertj.core.api.Assertions.*;

class CardEligibilityServiceTest {
	private final CardEligibilityService service = new CardEligibilityService();

	@ParameterizedTest
	@CsvSource({"500,PLATINUM,40000", "300,GOLD,20000", "150,VISA,10000"})
	void allocatesExactLimitAndRequiresConsentForOtherProducts(int score, CardType type, String limit) {
		for (CardType requested : CardType.values()) {
			var result = service.assess(score, requested);
			assertThat(result.type()).isEqualTo(type);
			assertThat(result.limit()).isEqualByComparingTo(limit);
			assertThat(result.outcome()).isEqualTo(requested == type ? ELIGIBLE : ACCEPTANCE_REQUIRED);
		}
	}

	@Test
	void documentsOnly() {
		var result = service.assess(50, CardType.GOLD);
		assertThat(result.outcome()).isEqualTo(ADDITIONAL_DOCUMENTS_REQUIRED);
		assertThat(result.type()).isNull();
		assertThat(result.limit()).isNull();
	}

	@ParameterizedTest
	@ValueSource(ints = {-1, 0, 51, 299, 501})
	void rejectsUnsupportedScores(int score) {
		assertThatIllegalArgumentException().isThrownBy(() -> service.assess(score, CardType.VISA));
	}
}
