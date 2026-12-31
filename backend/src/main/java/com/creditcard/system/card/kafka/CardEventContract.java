package com.creditcard.system.card.kafka;

import com.creditcard.system.card.service.CardAuditService.StatusChange;
import com.creditcard.system.card.service.CardIssuanceService.Assessment;
import com.creditcard.system.card.service.CardIssuanceService.Status;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;

/** Integration boundary. The team adapter must validate origin, assessment and consent before returning input. */
public interface CardEventContract {
	Assessment decodeVerified(ConsumerRecord<String, String> event);
	ProducerRecord<String, String> outcome(String application, Status result);
	ProducerRecord<String, String> status(StatusChange change);
}
