package com.creditcard.system.card.service;

/** Implement with a verified private delivery channel. Never log the PIN. */
public interface TemporaryPinDelivery {
	void deliver(String ownerRef, Long cardId, String temporaryPin);
}
