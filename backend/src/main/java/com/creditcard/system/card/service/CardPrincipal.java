package com.creditcard.system.card.service;

/** Implement on the authenticated principal using the team's verified customer mapping. */
public interface CardPrincipal {
	String ownerRef();

	java.time.Instant identityVerifiedAt();
}
