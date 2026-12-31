package com.creditcard.system.rating.repository;

import com.creditcard.system.rating.entity.CreditRatingResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CreditRatingResultRepository extends JpaRepository<CreditRatingResult, Long> {

    Optional<CreditRatingResult> findByApplicationApplicationId(Long applicationId);
}
