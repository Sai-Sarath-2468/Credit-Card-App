package com.creditcard.system.application;

import com.creditcard.system.application.dto.ApplicationRequest;
import com.creditcard.system.application.dto.ApplicationStatusRequest;
import com.creditcard.system.application.entity.ApplicationStatus;
import com.creditcard.system.application.entity.CreditCardApplication;
import com.creditcard.system.application.repository.CreditCardApplicationRepository;
import com.creditcard.system.application.service.CreditCardApplicationService;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.repository.CustomerRepository;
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
class CreditCardApplicationPersistenceTest {

    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private CreditCardApplicationRepository applicationRepository;
    @Autowired
    private CreditCardApplicationService applicationService;
    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsApplicationSnapshotAndStatusHistoryAgainstCustomer() {
        Customer customer = new Customer();
        customer.setFirstName("Integration");
        customer.setLastName("Test");
        customer.setMobileNumber("9" + String.format("%09d", Math.abs(System.nanoTime() % 1_000_000_000L)));
        customer.setEmail("application-test-" + UUID.randomUUID() + "@example.com");
        Customer savedCustomer = customerRepository.saveAndFlush(customer);

        ApplicationRequest request = new ApplicationRequest();
        request.setCustomerId(savedCustomer.getCustomerId());
        request.setOccupation("Engineer");
        request.setDesignation("Staff Engineer");
        request.setCompanyName("Snapshot Corp");
        request.setAnnualSalary(new BigDecimal("123456.78"));
        request.setExistingCreditCardCount(1);

        var submitted = applicationService.submit(request);
        ApplicationStatusRequest statusRequest = new ApplicationStatusRequest();
        statusRequest.setStatus(ApplicationStatus.UNDER_REVIEW);
        statusRequest.setNote("Documents being reviewed");
        applicationService.updateStatus(submitted.getApplicationId(), statusRequest);
        entityManager.flush();
        entityManager.clear();

        CreditCardApplication persisted = applicationRepository.findById(submitted.getApplicationId())
                .orElseThrow();
        assertEquals(savedCustomer.getCustomerId(), persisted.getCustomer().getCustomerId());
        assertEquals("Snapshot Corp", persisted.getCompanyName());
        assertEquals(new BigDecimal("123456.78"), persisted.getAnnualSalary());
        assertEquals(1, persisted.getExistingCreditCardCount());
        assertEquals(ApplicationStatus.UNDER_REVIEW, persisted.getStatus());
        assertEquals(2, persisted.getStatusHistory().size());
        assertNotNull(persisted.getSubmittedAt());
    }
}
