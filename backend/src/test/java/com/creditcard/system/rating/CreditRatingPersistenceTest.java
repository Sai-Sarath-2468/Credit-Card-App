package com.creditcard.system.rating;

import com.creditcard.system.application.dto.ApplicationRequest;
import com.creditcard.system.application.service.CreditCardApplicationService;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.repository.CustomerRepository;
import com.creditcard.system.rating.entity.CreditRatingResult;
import com.creditcard.system.rating.entity.RatingOutcome;
import com.creditcard.system.rating.repository.CreditRatingResultRepository;
import com.creditcard.system.rating.service.CreditRatingService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class CreditRatingPersistenceTest {

    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private CreditCardApplicationService applicationService;
    @Autowired
    private CreditRatingService creditRatingService;
    @Autowired
    private CreditRatingResultRepository ratingRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsRatingResultLinkedToApplicationAndCustomer() {
        Customer customer = new Customer();
        customer.setFirstName("Rating");
        customer.setLastName("Test");
        customer.setMobileNumber("8" + String.format("%09d", Math.abs(System.nanoTime() % 1_000_000_000L)));
        customer.setEmail("rating-test-" + UUID.randomUUID() + "@example.com");
        Customer savedCustomer = customerRepository.saveAndFlush(customer);

        ApplicationRequest request = new ApplicationRequest();
        request.setCustomerId(savedCustomer.getCustomerId());
        request.setOccupation("Engineer");
        request.setDesignation("Software Engineer");
        request.setCompanyName("Rating Test Corp");
        request.setAnnualSalary(new BigDecimal("123456.78"));
        request.setExistingCreditCardCount(1);
        var application = applicationService.submit(request);

        CreditRatingResult automaticallyCreated = ratingRepository
                .findByApplicationApplicationId(application.getApplicationId()).orElseThrow();
        assertEquals(150, automaticallyCreated.getCreditScore());
        var calculated = creditRatingService.calculateForApplication(application.getApplicationId());
        entityManager.flush();
        entityManager.clear();

        CreditRatingResult persisted = ratingRepository.findByApplicationApplicationId(
                application.getApplicationId()).orElseThrow();
        assertEquals(150, persisted.getCreditScore());
        assertEquals(RatingOutcome.VISA_CARD, persisted.getOutcome());
        assertEquals(new BigDecimal("10000.00"), persisted.getApprovedLimit());
        assertEquals(application.getApplicationId(), persisted.getApplication().getApplicationId());
        assertEquals(savedCustomer.getCustomerId(), persisted.getApplication().getCustomer().getCustomerId());
        assertNotNull(persisted.getCalculatedAt());
        assertEquals(automaticallyCreated.getRatingId(), persisted.getRatingId());
        assertEquals(calculated.getRatingId(), persisted.getRatingId());
    }
}
