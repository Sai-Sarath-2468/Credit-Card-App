package com.creditcard.system.card.dto;

import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.enums.CardStatus;
import com.creditcard.system.card.enums.CardType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CardView(Long id, String number, CardType type, CardStatus status, BigDecimal creditLimit,
		LocalDate expiryDate, boolean ecommerce, boolean pos, boolean atm) {
	public static CardView from(CreditCard card) {
		return new CardView(card.getId(), card.maskedNumber(), card.getCardType(), card.getStatus(),
				card.getCreditLimit(), card.getExpiryDate(), card.isEcommerceEnabled(),
				card.isPosEnabled(), card.isAtmEnabled());
	}
}
