package com.creditcard.system.application.entity;

import com.creditcard.system.card.enums.CardType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "card_offer_acceptances")
@Getter
@NoArgsConstructor
public class OfferAcceptance {
    @Id
    @Column(name = "application_id")
    private Long applicationId;

    @Column(name = "owner_ref", nullable = false, length = 36, updatable = false)
    private String ownerRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "accepted_offer", nullable = false, length = 20, updatable = false)
    private CardType acceptedOffer;

    @Column(name = "accepted_at", nullable = false, updatable = false)
    private Instant acceptedAt;

    public OfferAcceptance(Long applicationId, String ownerRef, CardType acceptedOffer) {
        this.applicationId = applicationId;
        this.ownerRef = ownerRef;
        this.acceptedOffer = acceptedOffer;
        this.acceptedAt = Instant.now();
    }
}
