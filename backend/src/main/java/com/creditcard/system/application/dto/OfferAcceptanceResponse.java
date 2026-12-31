package com.creditcard.system.application.dto;

import com.creditcard.system.card.enums.CardType;

import java.math.BigDecimal;

public record OfferAcceptanceResponse(String status, Long cardId, CardType cardType, BigDecimal creditLimit) {}
