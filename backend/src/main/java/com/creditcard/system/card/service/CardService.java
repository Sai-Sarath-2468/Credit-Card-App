package com.creditcard.system.card.service;

import com.creditcard.system.card.dto.CardView;
import com.creditcard.system.card.entity.CreditCard;
import com.creditcard.system.card.repository.CreditCardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardService {
	private final CreditCardRepository cards;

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
}
