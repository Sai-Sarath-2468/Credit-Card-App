package com.creditcard.system.card.service;

import com.creditcard.system.card.entity.CardAudit;
import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.enums.CardType;
import com.creditcard.system.card.repository.CreditCardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.ZoneOffset;

import static com.creditcard.system.card.service.CardEligibilityService.Outcome.*;

@Service
@RequiredArgsConstructor
public class CardIssuanceService {
	private final CardEligibilityService eligibility;
	private final CreditCardRepository cards;
	private final CardNumberGenerator numbers;
	private final CardPinService pins;
	private final CardAuditService audit;
	private final ObjectProvider<TemporaryPinDelivery> delivery;

	// Internal input from a trusted assessment adapter. Consent must be bound to this offer.
	public record Assessment(String application, String owner, int score, CardType requested, CardType accepted) {
		public Assessment {
			if (application == null || application.isBlank() || application.length() > 128
					|| owner == null || owner.isBlank() || owner.length() > 128 || requested == null) {
				throw new IllegalArgumentException("Invalid assessment");
			}
		}

		@Override
		public String toString() {
			return "Assessment[redacted]";
		}
	}

	public enum Status { ISSUED, ALREADY_ISSUED, NEEDS_DOCUMENTS, NEEDS_ACCEPTANCE }

	@Transactional
	public Status issue(Assessment input) {
		var decision = eligibility.assess(input.score(), input.requested());
		if (cards.existsByApplicationRef(input.application())) {
			return Status.ALREADY_ISSUED;
		}
		if (decision.outcome() == ADDITIONAL_DOCUMENTS_REQUIRED) {
			return Status.NEEDS_DOCUMENTS;
		}
		if (decision.outcome() == ACCEPTANCE_REQUIRED && input.accepted() != decision.type()) {
			return Status.NEEDS_ACCEPTANCE;
		}

		TemporaryPinDelivery channel = delivery.getIfAvailable();
		if (channel == null) {
			throw new IllegalStateException("Secure PIN delivery unavailable");
		}
		String number = numbers.generate();
		String pin = pins.temporaryPin();
		CreditCard card = cards.saveAndFlush(new CreditCard(input.owner(), input.application(), number,
				decision.type(), decision.limit(), pins.hash(pin), LocalDate.now(ZoneOffset.UTC).plusYears(3)));
		audit.record(card, CardAudit.Action.ISSUED);
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				try {
					channel.deliver(input.owner(), card.getId(), pin);
				} catch (RuntimeException failure) {
					// Provider exceptions can include the message body. Do not propagate those details.
					throw new IllegalStateException("PIN delivery failed after issuance. Recovery required.");
				}
			}
		});
		return Status.ISSUED;
	}
}
