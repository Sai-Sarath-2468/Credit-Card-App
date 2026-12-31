package com.creditcard.system.application.repository;

import com.creditcard.system.application.entity.CreditCardApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditCardApplicationRepository
        extends JpaRepository<CreditCardApplication, Long> {

    List<CreditCardApplication> findByCustomerCustomerIdOrderBySubmittedAtDesc(Long customerId);
}
