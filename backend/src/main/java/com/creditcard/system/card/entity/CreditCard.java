package com.creditcard.system.card.entity;

import com.creditcard.system.card.enums.CardStatus;
import com.creditcard.system.card.enums.CardType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "credit_cards")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditCard {

	@JsonIgnore
	@NotBlank
	@Size(max = 128)
	@Column(name = "owner_ref", nullable = false, updatable = false, length = 128)
	private String ownerRef;

	@JsonIgnore
	@NotBlank
	@Size(max = 128)
	@Column(name = "application_ref", unique = true, nullable = false, updatable = false, length = 128)
	private String applicationRef;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@JsonIgnore
	@Getter(AccessLevel.NONE)
	@NotNull
	@Pattern(regexp = "[0-9]{16}")
	@Column(name = "card_number", nullable = false, unique = true, length = 16, updatable = false)
	private String cardNumber;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "card_type", nullable = false, length = 20)
	private CardType cardType;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private CardStatus status = CardStatus.PENDING_ACTIVATION;

	@NotNull
	@Positive
	@Digits(integer = 10, fraction = 2)
	@Column(name = "credit_limit", nullable = false, precision = 12, scale = 2)
	private BigDecimal creditLimit;

	@JsonIgnore
	@Getter(AccessLevel.NONE)
	@NotBlank
	@Size(min = 32, max = 255)
	@Column(name = "pin_hash", nullable = false, length = 255)
	private String pinHash;

	@CreationTimestamp
	@Column(name = "issued_at", nullable = false, updatable = false)
	private Instant issuedAt;

	@NotNull
	@Column(name = "expiry_date", nullable = false)
	private LocalDate expiryDate;

	@Column(name = "ecommerce_enabled", nullable = false)
	private boolean ecommerceEnabled;

	@Column(name = "pos_enabled", nullable = false)
	private boolean posEnabled;

	@Column(name = "atm_enabled", nullable = false)
	private boolean atmEnabled;

	@Column(name = "failed_pin_attempts", nullable = false)
	private int failedPinAttempts;

	@Version
	private long version;

	@JsonIgnore
	@Column(name = "pin_locked_until")
	private Instant pinLockedUntil;

	public boolean matchesPin(java.util.function.Predicate<String> verifier) {
		return verifier.test(pinHash);
	}

	public void failedPin(Instant now) {
		if (++failedPinAttempts >= 3) {
			pinLockedUntil = now.plusSeconds(900);
			failedPinAttempts = 0;
		}
	}

	public void activate(String hash) {
		if (status != CardStatus.PENDING_ACTIVATION) {
			throw new IllegalStateException("Activation unavailable");
		}
		pinHash = hash;
		pinLockedUntil = null;
		failedPinAttempts = 0;
		status = CardStatus.ACTIVE;
	}

	public void changePin(String hash) {
		if (status != CardStatus.ACTIVE) {
			throw new IllegalStateException("Active card required");
		}
		pinHash = hash;
		pinLockedUntil = null;
		failedPinAttempts = 0;
	}

	public void configure(boolean ecommerce, boolean pos, boolean atm) {
		ecommerceEnabled = ecommerce;
		posEnabled = pos;
		atmEnabled = atm;
	}

	public void block() {
		if (status != CardStatus.ACTIVE) {
			throw new IllegalStateException("Active card required");
		}
		status = CardStatus.TEMPORARILY_BLOCKED;
	}

	public void unblock() {
		if (status != CardStatus.TEMPORARILY_BLOCKED) {
			throw new IllegalStateException("Blocked card required");
		}
		status = CardStatus.ACTIVE;
	}

	public void deactivate() {
		requestedType = null;
		requestedLimit = null;
		status = CardStatus.DEACTIVATED;
		configure(false, false, false);
	}

	@Digits(integer = 10, fraction = 2)
	@Column(name = "requested_limit", precision = 12, scale = 2)
	private BigDecimal requestedLimit;

	public void requestIncrease(BigDecimal target) {
		if (target.compareTo(creditLimit) <= 0) {
			throw new IllegalArgumentException("Requested limit must exceed current limit");
		}
		if (requestedLimit != null) {
			throw new IllegalStateException("Increase already pending");
		}
		requestedLimit = target;
	}

	@Enumerated(EnumType.STRING)
	@Column(name = "requested_type", length = 20)
	private CardType requestedType;

	public void requestUpgrade(CardType target) {
		boolean higher = switch (cardType) {
			case VISA -> target == CardType.GOLD || target == CardType.PLATINUM;
			case GOLD -> target == CardType.PLATINUM;
			case PLATINUM -> false;
		};
		if (!higher) {
			throw new IllegalArgumentException("Select a higher card type");
		}
		if (requestedType != null) {
			throw new IllegalStateException("Upgrade already pending");
		}
		requestedType = target;
	}

	public String maskedNumber() {
		return "**** **** **** " + cardNumber.substring(12);
	}

	public CreditCard(String ownerRef, String applicationRef, String cardNumber, CardType cardType, BigDecimal creditLimit,
			String pinHash, LocalDate expiryDate) {
		this.ownerRef = ownerRef;
		this.applicationRef = applicationRef;
		this.cardNumber = cardNumber;
		this.cardType = cardType;
		this.creditLimit = creditLimit;
		this.pinHash = pinHash;
		this.expiryDate = expiryDate;
	}
}
