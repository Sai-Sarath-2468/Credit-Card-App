package com.creditcard.system.card.kafka;

import com.creditcard.system.card.enums.CardType;
import com.creditcard.system.card.service.CardIssuanceService.Assessment;
import com.creditcard.system.card.service.CardIssuanceService.Status;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@EmbeddedKafka(partitions = 1, topics = {"test-input", "test-output"},
		bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@SpringBootTest(properties = {"card.kafka.enabled=true", "card.kafka.assessments=test-input",
		"card.kafka.group=card-test", "spring.kafka.consumer.auto-offset-reset=earliest",
		"spring.datasource.url=jdbc:h2:mem:card-kafka;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa", "spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"logging.level.kafka=WARN", "logging.level.org.apache.kafka=WARN"})
@DirtiesContext
class CardKafkaIntegrationTest {
	@MockitoBean CardEventContract contract;
	@Autowired KafkaTemplate<String, String> producer;
	@Autowired EmbeddedKafkaBroker broker;

	@Test
	void consumesAssessmentAndPublishesDocumentRequestWithoutPinDelivery() throws Exception {
		when(contract.decodeVerified(any())).thenReturn(new Assessment("test-app", "test-owner", 50, CardType.GOLD, null));
		when(contract.outcome("test-app", Status.NEEDS_DOCUMENTS))
				.thenReturn(new ProducerRecord<>("test-output", "test-result"));
		try (var consumer = new KafkaConsumer<>(Map.of("bootstrap.servers", broker.getBrokersAsString(),
				"enable.auto.commit", false), new StringDeserializer(), new StringDeserializer())) {
			var partition = new TopicPartition("test-output", 0);
			consumer.assign(List.of(partition));
			consumer.seek(partition, 0);
			producer.send("test-input", "synthetic").get(15, TimeUnit.SECONDS);
			var results = consumer.poll(Duration.ofSeconds(20));
			assertThat(results.records(partition)).singleElement().satisfies(record ->
					assertThat(record.value()).isEqualTo("test-result"));
		}
	}
}
