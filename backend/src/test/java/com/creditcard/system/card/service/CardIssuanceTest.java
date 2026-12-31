package com.creditcard.system.card.service;

import com.creditcard.system.card.repository.CreditCardRepository;
import com.creditcard.system.card.service.CardIssuanceService.Assessment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static com.creditcard.system.card.enums.CardType.*;
import static com.creditcard.system.card.service.CardIssuanceService.Status.*;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:card-issuance;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver"
})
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
	void failedDeliveryDoesNotLeakPinOrIssueAnotherCard() {
		when(pins.temporaryPin()).thenReturn("009999");
		when(pins.hash("009999")).thenReturn("synthetic-hash-placeholder-for-testing");
		doThrow(new IllegalStateException("009999")).when(delivery).deliver(anyString(), anyLong(), anyString());
		var input = new Assessment("delivery-failure", "customer", 500, PLATINUM, null);
		assertThatThrownBy(() -> service.issue(input)).hasMessageContaining("Recovery required")
				.hasMessageNotContaining("009999").hasNoCause();
		assertThat(service.issue(input)).isEqualTo(ALREADY_ISSUED);
		assertThat(input.toString()).doesNotContain("customer");
	}

	@Test
	void verifiedAcceptanceIssuesOnlyOnce() {
		long before = audits.count();
		when(pins.temporaryPin()).thenReturn("003456");
		when(pins.hash("003456")).thenReturn("synthetic-hash-placeholder-for-testing");
		var accepted = new Assessment("accepted", "customer", 300, VISA, GOLD);
		assertThat(service.issue(accepted)).isEqualTo(ISSUED);
		assertThat(service.issue(accepted)).isEqualTo(ALREADY_ISSUED);
		verify(delivery).deliver(eq("customer"), anyLong(), eq("003456"));
		verify(pins).temporaryPin();
		assertThat(audits.count()).isEqualTo(before + 1);
	}
}
