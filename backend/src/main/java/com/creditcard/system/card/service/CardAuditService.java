package com.creditcard.system.card.service;

import com.creditcard.system.card.entity.CardAudit;
import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.repository.CardAuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CardAuditService {
	private final CardAuditRepository audits;

	@Transactional(propagation = Propagation.MANDATORY)
	public void record(CreditCard card, CardAudit.Action action) {
		audits.save(new CardAudit(card, action));
	}
}
