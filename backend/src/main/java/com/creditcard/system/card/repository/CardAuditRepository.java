package com.creditcard.system.card.repository;

import com.creditcard.system.card.entity.CardAudit;
import org.springframework.data.repository.Repository;

public interface CardAuditRepository extends Repository<CardAudit, Long> {
	CardAudit save(CardAudit audit);
	long count();
}
