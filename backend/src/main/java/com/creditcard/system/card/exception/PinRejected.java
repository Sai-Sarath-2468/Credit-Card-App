package com.creditcard.system.card.exception;

public class PinRejected extends RuntimeException {
	public PinRejected() {
		super("PIN verification unavailable or unsuccessful");
	}
}
