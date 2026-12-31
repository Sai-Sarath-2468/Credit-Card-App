package com.creditcard.system.card.service;

import com.creditcard.system.card.repository.CreditCardRepository;
import com.creditcard.system.card.service.CardIssuanceService.Assessment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static com.creditcard.system.card.enums.CardType.*;
import static com.creditcard.system.card.service.CardIssuanceService.Status.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest
class CardIssuanceTest {
	@Autowired com.creditcard.system.card.repository.CardAuditRepository audits;
	@Autowired CardIssuanceService service;
	@Autowired CreditCardRepository cards;
	@MockitoBean TemporaryPinDelivery delivery;
	@MockitoBean CardPinService pins;

	@Test
	void noSecretsOrCardBeforeApproval() {
		assertThat(service.issue(new Assessment("docs", "customer", 50, GOLD, GOLD))).isEqualTo(NEEDS_DOCUMENTS);
		assertThat(service.issue(new Assessment("offer", "customer", 300, VISA, null))).isEqualTo(NEEDS_ACCEPTANCE);
		assertThat(service.issue(new Assessment("offer", "customer", 300, VISA, PLATINUM))).isEqualTo(NEEDS_ACCEPTANCE);
		verifyNoInteractions(pins, delivery);
		assertThat(cards.existsByApplicationRef("docs")).isFalse();
		assertThat(cards.existsByApplicationRef("offer")).isFalse();
	}

	@Test
	void verifiedAcceptanceIssuesOnlyOnce() {
		when(pins.temporaryPin()).thenReturn("003456");
		when(pins.hash("003456")).thenReturn("synthetic-hash-placeholder-for-testing");
		var accepted = new Assessment("accepted", "customer", 300, VISA, GOLD);
		assertThat(service.issue(accepted)).isEqualTo(ISSUED);
		assertThat(service.issue(accepted)).isEqualTo(ALREADY_ISSUED);
		verify(delivery).deliver(eq("customer"), anyLong(), eq("003456"));
		verify(pins).temporaryPin();
		assertThat(audits.count()).isOne();
	}
}
