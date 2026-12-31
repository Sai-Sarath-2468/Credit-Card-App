package com.creditcard.system.card.service;

import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.enums.CardType;
import com.creditcard.system.card.repository.CreditCardRepository;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardServiceTest {
	private final CreditCardRepository cards = mock(CreditCardRepository.class);
	private final CardService service = new CardService(cards);
	private final CreditCard card = new CreditCard("owner", "app", "0000000000001234", CardType.GOLD,
			BigDecimal.valueOf(20000), "synthetic-hash-placeholder-for-testing", LocalDate.now().plusYears(1));

	@BeforeEach
	void authenticate() {
		CardPrincipal customer = () -> "owner";
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(customer, null, List.of()));
		when(cards.findByIdAndOwnerRef(1L, "owner")).thenReturn(Optional.of(card));
	}

	@AfterEach
	void clear() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void onlyReturnsOwnedCards() {
		when(cards.findByOwnerRefOrderById("owner")).thenReturn(List.of(card));
		assertThat(service.list()).containsExactly(service.get(1));
		assertThatThrownBy(() -> service.get(2)).isInstanceOf(NoSuchElementException.class);
		verify(cards).findByIdAndOwnerRef(2L, "owner");
	}

	@Test
	void deniesMissingIdentity() {
		clear();
		assertThatThrownBy(service::list).isInstanceOf(AccessDeniedException.class);
		verifyNoInteractions(cards);
	}
}
