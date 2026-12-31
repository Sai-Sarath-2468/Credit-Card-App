package com.creditcard.system.card.service;

import com.creditcard.system.card.dto.CardRequests.Controls;
import com.creditcard.system.card.dto.CardRequests.Increase;
import com.creditcard.system.card.dto.CardRequests.Pin;
import com.creditcard.system.card.dto.CardRequests.Upgrade;
import com.creditcard.system.card.dto.CardView;
import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.enums.CardStatus;
import com.creditcard.system.card.exception.PinRejected;
import com.creditcard.system.card.repository.CreditCardRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;

import static com.creditcard.system.card.entity.CardAudit.Action.*;

@Service
@Transactional(readOnly = true)
public class CardService {
	private final CreditCardRepository cards;
	private final CardPinService pins;
	private final CardAuditService audit;
	private final SessionPinDelivery pinDelivery;

	@Autowired
	public CardService(CreditCardRepository cards, CardPinService pins, CardAuditService audit,
			SessionPinDelivery pinDelivery) {
		this.cards = cards;
		this.pins = pins;
		this.audit = audit;
		this.pinDelivery = pinDelivery;
	}

	public CardService(CreditCardRepository cards, CardPinService pins, CardAuditService audit) {
		this(cards, pins, audit, new SessionPinDelivery());
	}

	private CreditCard locked(long id) {
		return cards.findLockedByIdAndOwnerRef(id, customer().ownerRef()).orElseThrow(NoSuchElementException::new);
	}

	@Transactional(noRollbackFor = PinRejected.class)
	public CardView activate(long id, Pin request) {
		CreditCard card = locked(id);
		requireRecentVerification();
		Instant now = Instant.now();
		if (card.getStatus() != CardStatus.PENDING_ACTIVATION
				|| !card.getIssuedAt().plusSeconds(86400).isAfter(now)) {
			throw new IllegalStateException("Activation unavailable");
		}
		card.activate(verifiedReplacement(card, request));
		audit.record(card, ACTIVATED);
		return CardView.from(card);
	}

	private String verifiedReplacement(CreditCard card, Pin request) {
		Instant now = Instant.now();
		if (card.getExpiryDate().isBefore(LocalDate.now(ZoneOffset.UTC))
				|| (card.getPinLockedUntil() != null && card.getPinLockedUntil().isAfter(now))) {
			throw new PinRejected();
		}
		if (!card.matchesPin(hash -> pins.matches(request.currentPin(), hash))) {
			card.failedPin(now);
			audit.record(card, PIN_FAILED);
			throw new PinRejected();
		}
		if (request.currentPin().equals(request.newPin())) {
			throw new IllegalArgumentException("Choose a different PIN");
		}
		return pins.hash(request.newPin());
	}

	@Transactional(noRollbackFor = PinRejected.class)
	public CardView changePin(long id, Pin request) {
		CreditCard card = active(id);
		card.changePin(verifiedReplacement(card, request));
		audit.record(card, PIN_CHANGED);
		return CardView.from(card);
	}

	private CreditCard active(long id) {
		CreditCard card = locked(id);
		if (card.getStatus() != CardStatus.ACTIVE || card.getExpiryDate().isBefore(LocalDate.now(ZoneOffset.UTC))) {
			throw new IllegalStateException("Active card required");
		}
		return card;
	}

	@Transactional
	public CardView controls(long id, Controls settings) {
		CreditCard card = active(id);
		card.configure(settings.ecommerce(), settings.pos(), settings.atm());
		audit.record(card, CONTROLS_CHANGED);
		return CardView.from(card);
	}

	@Transactional
	public CardView block(long id) {
		CreditCard card = active(id);
		card.block();
		audit.record(card, BLOCKED);
		return CardView.from(card);
	}

	@Transactional
	public CardView unblock(long id) {
		CreditCard card = locked(id);
		if (card.getExpiryDate().isBefore(LocalDate.now(ZoneOffset.UTC))) {
			throw new IllegalStateException("Card expired");
		}
		card.unblock();
		audit.record(card, UNBLOCKED);
		return CardView.from(card);
	}

	private void requireRecentVerification() {
		Instant verified = customer().identityVerifiedAt();
		Instant now = Instant.now();
		if (verified == null || verified.isAfter(now) || verified.isBefore(now.minusSeconds(300))) {
			throw new AccessDeniedException("Recent identity verification required");
		}
	}

	@Transactional
	public CardView deactivate(long id) {
		CreditCard card = locked(id);
		requireRecentVerification();
		card.deactivate();
		audit.record(card, DEACTIVATED);
		return CardView.from(card);
	}

	public BigDecimal limit(long id) {
		return owned(id).getCreditLimit();
	}

	@Transactional
	public CardView requestIncrease(long id, Increase request) {
		CreditCard card = active(id);
		card.requestIncrease(request.amount());
		audit.record(card, LIMIT_REQUESTED);
		return CardView.from(card);
	}

	@Transactional
	public CardView requestUpgrade(long id, Upgrade request) {
		CreditCard card = active(id);
		card.requestUpgrade(request.type());
		audit.record(card, UPGRADE_REQUESTED);
		return CardView.from(card);
	}

	private CardPrincipal customer() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CardPrincipal principal)
				|| principal.ownerRef() == null || principal.ownerRef().isBlank()) {
			throw new AccessDeniedException("Customer authentication required");
		}
		return principal;
	}

	private CreditCard owned(long id) {
		return cards.findByIdAndOwnerRef(id, customer().ownerRef()).orElseThrow(NoSuchElementException::new);
	}

	public List<CardView> list() {
		return cards.findByOwnerRefOrderById(customer().ownerRef()).stream().map(CardView::from).toList();
	}

	public CardView get(long id) {
		return CardView.from(owned(id));
	}

	@Transactional
	public String consumeActivationPin(long id) {
		CreditCard card = owned(id);
		if (card.getStatus() != CardStatus.PENDING_ACTIVATION
				|| !card.getIssuedAt().plusSeconds(86400).isAfter(Instant.now())) {
			throw new IllegalStateException("Activation PIN unavailable");
		}
		String pin = pinDelivery.consume(customer().ownerRef(), id);
		if (pin == null) throw new IllegalStateException("Activation PIN was already viewed or expired");
		return pin;
	}
}
