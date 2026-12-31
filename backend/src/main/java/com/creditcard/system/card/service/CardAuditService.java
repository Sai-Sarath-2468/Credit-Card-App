package com.creditcard.system.card.service;

import com.creditcard.system.card.entity.CardAudit;
import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.repository.CardAuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.context.ApplicationEventPublisher;
import com.creditcard.system.card.enums.CardStatus;

@Service
@RequiredArgsConstructor
public class CardAuditService {
	private final CardAuditRepository audits;
	private final ApplicationEventPublisher events;

	public record StatusChange(Long auditId, String application, CardStatus status) {}

	@Transactional(propagation = Propagation.MANDATORY)
	public void record(CreditCard card, CardAudit.Action action) {
		CardAudit entry = audits.save(new CardAudit(card, action));
		switch (action) {
			case ACTIVATED, BLOCKED, UNBLOCKED, DEACTIVATED ->
					events.publishEvent(new StatusChange(entry.getId(), card.getApplicationRef(), card.getStatus()));
			default -> { }
		}
	}
}
