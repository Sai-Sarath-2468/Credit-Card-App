package com.creditcard.system.card.repository;

import com.creditcard.system.card.entity.CreditCard;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditCardRepository extends JpaRepository<CreditCard, Long> {

	boolean existsByCardNumber(String cardNumber);

	boolean existsByApplicationRef(String applicationRef);
}
