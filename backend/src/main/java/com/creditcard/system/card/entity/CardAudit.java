package com.creditcard.system.card.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "card_audit")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class CardAudit {
	public enum Action {
		ISSUED, ACTIVATED, PIN_FAILED, PIN_CHANGED, CONTROLS_CHANGED,
		BLOCKED, UNBLOCKED, DEACTIVATED, LIMIT_REQUESTED, UPGRADE_REQUESTED
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "card_id", updatable = false)
	private CreditCard card;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private Action action;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant occurredAt;

	public CardAudit(CreditCard card, Action action) {
		this.card = card;
		this.action = action;
	}
}
