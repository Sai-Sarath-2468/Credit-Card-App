package com.creditcard.system.card.kafka;

import com.creditcard.system.card.enums.CardStatus;
import com.creditcard.system.card.enums.CardType;
import com.creditcard.system.card.service.CardAuditService.StatusChange;
import com.creditcard.system.card.service.CardIssuanceService;
import com.creditcard.system.card.service.CardIssuanceService.Assessment;
import com.creditcard.system.card.service.CardIssuanceService.Status;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class CardKafkaBridgeTest {
	private final CardEventContract contract = mock(CardEventContract.class);
	private final CardIssuanceService issuance = mock(CardIssuanceService.class);
	@SuppressWarnings("unchecked")
	private final KafkaTemplate<String, String> producer = mock(KafkaTemplate.class);
	private final CardKafkaBridge bridge = new CardKafkaBridge(contract, issuance, producer);
	private final ConsumerRecord<String, String> event = new ConsumerRecord<>("test", 0, 1, "key", "input");
	private final ProducerRecord<String, String> record = new ProducerRecord<>("test-out", "output");

	@Test
	void sendsDocumentRequestToApplicationAdapter() {
		var input = new Assessment("app", "owner", 50, CardType.GOLD, null);
		when(contract.decodeVerified(event)).thenReturn(input);
		when(issuance.issue(input)).thenReturn(Status.NEEDS_DOCUMENTS);
		when(contract.outcome("app", Status.NEEDS_DOCUMENTS)).thenReturn(record);
		when(producer.send(record)).thenReturn(CompletableFuture.completedFuture(null));
		bridge.receive(event);
		verify(producer).send(record);
	}

	@Test
	void rejectsUnverifiedAssessmentBeforeIssuance() {
		when(contract.decodeVerified(event)).thenThrow(SecurityException.class);
		assertThatThrownBy(() -> bridge.receive(event)).isInstanceOf(SecurityException.class);
		verifyNoInteractions(issuance, producer);
	}

	@Test
	void propagatesStatusSendFailure() {
		var change = new StatusChange(42L, "app", CardStatus.ACTIVE);
		when(contract.status(change)).thenReturn(record);
		when(producer.send(record)).thenReturn(CompletableFuture.failedFuture(new IllegalStateException()));
		assertThatThrownBy(() -> bridge.publish(change)).hasCauseInstanceOf(IllegalStateException.class);
	}
}
