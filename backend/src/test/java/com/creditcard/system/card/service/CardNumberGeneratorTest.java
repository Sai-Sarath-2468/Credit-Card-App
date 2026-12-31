package com.creditcard.system.card.service;

import com.creditcard.system.card.repository.CreditCardRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardNumberGeneratorTest {
	private final CreditCardRepository repository = mock(CreditCardRepository.class);
	private final CardNumberGenerator generator = new CardNumberGenerator(repository);

	@Test
	void retriesCollision() {
		when(repository.existsByCardNumber(anyString())).thenReturn(true, false);
		assertThat(generator.generate()).matches("0000[0-9]{12}");
		verify(repository, times(2)).existsByCardNumber(anyString());
	}

	@Test
	void stopsOnRepeatedCollisions() {
		when(repository.existsByCardNumber(anyString())).thenReturn(true);
		assertThatIllegalStateException().isThrownBy(generator::generate);
		verify(repository, times(10)).existsByCardNumber(anyString());
	}
}
