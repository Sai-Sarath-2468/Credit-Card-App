package com.creditcard.system.card.repository;

import com.creditcard.system.card.entity.CreditCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditCardRepository extends JpaRepository<CreditCard, Long> {

	List<CreditCard> findByOwnerRefOrderById(String ownerRef);

	@org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
	Optional<CreditCard> findLockedByIdAndOwnerRef(Long id, String ownerRef);

	Optional<CreditCard> findByIdAndOwnerRef(Long id, String ownerRef);

	boolean existsByCardNumber(String cardNumber);

	boolean existsByApplicationRef(String applicationRef);
}
