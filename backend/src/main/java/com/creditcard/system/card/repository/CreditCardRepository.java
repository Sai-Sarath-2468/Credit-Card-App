package com.creditcard.system.card.repository;

import com.creditcard.system.card.entity.CreditCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface CreditCardRepository extends JpaRepository<CreditCard, Long> {

	List<CreditCard> findByOwnerRefOrderById(String ownerRef);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<CreditCard> findLockedByIdAndOwnerRef(Long id, String ownerRef);

	Optional<CreditCard> findByIdAndOwnerRef(Long id, String ownerRef);

	boolean existsByCardNumber(String cardNumber);

	boolean existsByApplicationRef(String applicationRef);

	Optional<CreditCard> findByApplicationRef(String applicationRef);
}
