package com.creditcard.system.card.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/** One-time private delivery to the authenticated local demo session. */
@Component
public class SessionPinDelivery implements TemporaryPinDelivery {
    private final ConcurrentHashMap<Long, Delivery> pending = new ConcurrentHashMap<>();

    @Override
    public void deliver(String ownerRef, Long cardId, String temporaryPin) {
        pending.put(cardId, new Delivery(ownerRef, temporaryPin));
    }

    public String consume(String ownerRef, Long cardId) {
        Delivery delivery = pending.get(cardId);
        if (delivery == null || !delivery.ownerRef().equals(ownerRef)) return null;
        return pending.remove(cardId, delivery) ? delivery.pin() : null;
    }

    private record Delivery(String ownerRef, String pin) {
        @Override public String toString() { return "Delivery[redacted]"; }
    }
}
