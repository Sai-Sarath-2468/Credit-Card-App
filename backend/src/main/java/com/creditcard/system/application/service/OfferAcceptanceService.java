package com.creditcard.system.application.service;

import com.creditcard.system.application.dto.OfferAcceptanceResponse;
import com.creditcard.system.application.entity.ApplicationStatus;
import com.creditcard.system.application.entity.CreditCardApplication;
import com.creditcard.system.application.entity.OfferAcceptance;
import com.creditcard.system.application.exception.ResourceNotFoundException;
import com.creditcard.system.application.repository.CreditCardApplicationRepository;
import com.creditcard.system.application.repository.OfferAcceptanceRepository;
import com.creditcard.system.card.enums.CardType;
import com.creditcard.system.card.repository.CreditCardRepository;
import com.creditcard.system.card.service.CardIssuanceService;
import com.creditcard.system.customer.service.CustomerPrincipal;
import com.creditcard.system.rating.entity.RatingOutcome;
import com.creditcard.system.rating.service.CreditRatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfferAcceptanceService {
    private final CreditCardApplicationRepository applications;
    private final OfferAcceptanceRepository acceptances;
    private final CreditRatingService ratings;
    private final CardIssuanceService issuance;
    private final CreditCardRepository cards;

    @Transactional
    public OfferAcceptanceResponse accept(long applicationId, CardType accepted, CustomerPrincipal principal) {
        CreditCardApplication application = applications.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (!principal.ownerRef().equals(application.getCustomer().getOwnerRef())) {
            throw new AccessDeniedException("Application access denied");
        }
        var rating = ratings.getForApplication(applicationId);
        CardType exactOffer = switch (rating.getOutcome()) {
            case PLATINUM_CARD -> CardType.PLATINUM;
            case GOLD_CARD -> CardType.GOLD;
            case VISA_CARD -> CardType.VISA;
            case ADDITIONAL_DOCUMENTS_REQUIRED -> null;
        };
        if (exactOffer == null) return new OfferAcceptanceResponse("NEEDS_DOCUMENTS", null, null, null);
        if (accepted != exactOffer) throw new IllegalArgumentException("Accept the exact offer shown for this application");

        OfferAcceptance previous = acceptances.findById(applicationId).orElse(null);
        if (previous != null && (previous.getAcceptedOffer() != accepted
                || !previous.getOwnerRef().equals(principal.ownerRef()))) {
            throw new IllegalStateException("A different offer was already accepted");
        }
        if (previous == null) acceptances.save(new OfferAcceptance(applicationId, principal.ownerRef(), accepted));

        var status = issuance.issue(new CardIssuanceService.Assessment(
                Long.toString(applicationId), principal.ownerRef(), rating.getCreditScore(), accepted, accepted));
        if (status == CardIssuanceService.Status.ISSUED) application.setStatus(ApplicationStatus.APPROVED);
        var card = cards.findByApplicationRef(Long.toString(applicationId))
                .filter(candidate -> principal.ownerRef().equals(candidate.getOwnerRef())).orElse(null);
        return new OfferAcceptanceResponse(status.name(), card == null ? null : card.getId(),
                card == null ? null : card.getCardType(), card == null ? null : card.getCreditLimit());
    }
}
