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

import com.creditcard.system.card.dto.CardRequests.Pin;
import com.creditcard.system.card.enums.CardStatus;
import com.creditcard.system.card.exception.PinRejected;
import java.time.Instant;

class CardServiceTest {
	private final CreditCardRepository cards = mock(CreditCardRepository.class);
	private final CardPinService pins = mock(CardPinService.class);
	private final CardAuditService audit = mock(CardAuditService.class);
	private final CardService service = new CardService(cards, pins, audit);
	private final CardPrincipal customer = mock(CardPrincipal.class);
	private final CreditCard card = new CreditCard("owner", "app", "0000000000001234", CardType.GOLD,
			BigDecimal.valueOf(20000), "synthetic-hash-placeholder-for-testing", LocalDate.now().plusYears(1));

	@BeforeEach
	void authenticate() {
		when(customer.ownerRef()).thenReturn("owner");
		when(customer.identityVerifiedAt()).thenReturn(Instant.now());
		when(cards.findLockedByIdAndOwnerRef(1L, "owner")).thenReturn(Optional.of(card));
		org.springframework.test.util.ReflectionTestUtils.setField(card, "issuedAt", Instant.now());
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(customer, null, List.of()));
		when(cards.findByIdAndOwnerRef(1L, "owner")).thenReturn(Optional.of(card));
	}

	@Test
	void activationRequiresRecentIdentityAndCorrectPin() {
		var request = new Pin("123456", "654321");
		when(customer.identityVerifiedAt()).thenReturn(Instant.now().minusSeconds(301), Instant.now());
		assertThatThrownBy(() -> service.activate(1, request)).isInstanceOf(AccessDeniedException.class);
		when(pins.matches(eq("123456"), anyString())).thenReturn(true);
		when(pins.hash("654321")).thenReturn("replacement-hash");
		assertThat(service.activate(1, request).status()).isEqualTo(CardStatus.ACTIVE);
		assertThatIllegalStateException().isThrownBy(() -> service.activate(1, request));
	}

	@Test
	void locksAfterThreeInvalidAttempts() {
		for (int i = 0; i < 4; i++) {
			assertThatThrownBy(() -> service.activate(1, new Pin("111111", "222222"))).isInstanceOf(PinRejected.class);
		}
		verify(pins, times(3)).matches(anyString(), anyString());
		verify(audit, times(3)).record(card, com.creditcard.system.card.entity.CardAudit.Action.PIN_FAILED);
		assertThat(card.getPinLockedUntil()).isAfter(Instant.now());
	}

	@Test
	void changesOnlyAnActiveCardsVerifiedPin() {
		var request = new Pin("123456", "456789");
		assertThatIllegalStateException().isThrownBy(() -> service.changePin(1, request));
		card.activate("first");
		assertThatThrownBy(() -> service.changePin(1, request)).isInstanceOf(PinRejected.class);
		assertThat(card.getFailedPinAttempts()).isOne();
		when(pins.matches("123456", "first")).thenReturn(true);
		assertThatIllegalArgumentException().isThrownBy(() -> service.changePin(1, new Pin("123456", "123456")));
		when(pins.hash("456789")).thenReturn("replacement");
		service.changePin(1, request);
		assertThat(card.matchesPin("replacement"::equals)).isTrue();
		assertThat(card.getFailedPinAttempts()).isZero();
	}

	@Test
	void configuresChannelsIndependentlyAfterActivation() {
		var settings = new com.creditcard.system.card.dto.CardRequests.Controls(true, false, true);
		assertThatIllegalStateException().isThrownBy(() -> service.controls(1, settings));
		card.activate("first");
		var view = service.controls(1, settings);
		assertThat(view.ecommerce()).isTrue();
		assertThat(view.pos()).isFalse();
		assertThat(view.atm()).isTrue();
	}

	@Test
	void blockingSuspendsControlsUntilUnblocked() {
		assertThatIllegalStateException().isThrownBy(() -> service.unblock(1));
		card.activate("first");
		card.configure(true, true, true);
		var blocked = service.block(1);
		assertThat(blocked.status()).isEqualTo(CardStatus.TEMPORARILY_BLOCKED);
		assertThat(blocked.atm() || blocked.pos() || blocked.ecommerce()).isFalse();
		assertThatIllegalStateException().isThrownBy(() -> service.changePin(1, new Pin("111111", "222222")));
		assertThat(service.unblock(1).atm()).isTrue();
		assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
	}

	@Test
	void permanentDeactivationRequiresVerificationAndCannotBeUndone() {
		card.activate("first");
		card.configure(true, true, true);
		service.block(1);
		when(customer.identityVerifiedAt()).thenReturn(null, Instant.now());
		assertThatThrownBy(() -> service.deactivate(1)).isInstanceOf(AccessDeniedException.class);
		assertThat(service.deactivate(1).status()).isEqualTo(CardStatus.DEACTIVATED);
		assertThat(card.isAtmEnabled()).isFalse();
		assertThatIllegalStateException().isThrownBy(() -> service.unblock(1));
		assertThatIllegalStateException().isThrownBy(() -> service.activate(1, new Pin("123456", "456789")));
	}

	@Test
	void increaseIsPendingAndDoesNotModifyCurrentLimit() {
		card.activate("first");
		var request = new com.creditcard.system.card.dto.CardRequests.Increase(BigDecimal.valueOf(25000));
		assertThatIllegalArgumentException().isThrownBy(() -> service.requestIncrease(1,
				new com.creditcard.system.card.dto.CardRequests.Increase(service.limit(1))));
		assertThat(service.requestIncrease(1, request).requestedLimit()).isEqualByComparingTo("25000");
		assertThat(service.limit(1)).isEqualByComparingTo("20000");
		assertThatIllegalStateException().isThrownBy(() -> service.requestIncrease(1, request));
		assertThat(service.deactivate(1).requestedLimit()).isNull();
	}

	@Test
	void onlyHigherProductsCanBeRequested() {
		card.activate("first");
		for (var type : List.of(CardType.VISA, CardType.GOLD)) {
			assertThatIllegalArgumentException().isThrownBy(() -> service.requestUpgrade(1,
					new com.creditcard.system.card.dto.CardRequests.Upgrade(type)));
		}
		var upgrade = new com.creditcard.system.card.dto.CardRequests.Upgrade(CardType.PLATINUM);
		assertThat(service.requestUpgrade(1, upgrade).requestedType()).isEqualTo(CardType.PLATINUM);
		assertThat(card.getCardType()).isEqualTo(CardType.GOLD);
		assertThatIllegalStateException().isThrownBy(() -> service.requestUpgrade(1, upgrade));
		assertThat(service.deactivate(1).requestedType()).isNull();
	}

	@Test
	void expiredTemporaryPinNeverReachesVerification() {
		org.springframework.test.util.ReflectionTestUtils.setField(card, "issuedAt", Instant.now().minusSeconds(86401));
		assertThatIllegalStateException().isThrownBy(() -> service.activate(1, new Pin("123456", "456789")));
		verifyNoInteractions(pins);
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
