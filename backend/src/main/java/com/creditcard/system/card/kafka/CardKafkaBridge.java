package com.creditcard.system.card.kafka;

import com.creditcard.system.card.service.CardAuditService.StatusChange;
import com.creditcard.system.card.service.CardIssuanceService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name = "card.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
public class CardKafkaBridge {
	private final CardEventContract contract;
	private final CardIssuanceService issuance;
	private final KafkaTemplate<String, String> producer;

	@KafkaListener(topics = "${card.kafka.assessments}", groupId = "${card.kafka.group}")
	public void receive(ConsumerRecord<String, String> event) {
		var input = contract.decodeVerified(event);
		var outcome = issuance.issue(input);
		producer.send(contract.outcome(input.application(), outcome)).orTimeout(10, TimeUnit.SECONDS).join();
	}

	@TransactionalEventListener
	public void publish(StatusChange change) {
		producer.send(contract.status(change)).orTimeout(10, TimeUnit.SECONDS).join();
	}
}
