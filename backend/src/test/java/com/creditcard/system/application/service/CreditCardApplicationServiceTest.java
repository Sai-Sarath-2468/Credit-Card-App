package com.creditcard.system.application.service;

import com.creditcard.system.application.dto.ApplicationRequest;
import com.creditcard.system.application.dto.ApplicationStatusRequest;
import com.creditcard.system.application.entity.ApplicationStatus;
import com.creditcard.system.application.entity.ApplicationStatusHistory;
import com.creditcard.system.application.entity.CreditCardApplication;
import com.creditcard.system.application.exception.ResourceNotFoundException;
import com.creditcard.system.application.repository.ApplicationStatusHistoryRepository;
import com.creditcard.system.application.repository.CreditCardApplicationRepository;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.repository.CustomerRepository;
import com.creditcard.system.rating.service.CreditRatingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditCardApplicationServiceTest {

    @Mock
    private CreditCardApplicationRepository applicationRepository;
    @Mock
    private ApplicationStatusHistoryRepository historyRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private CreditRatingService creditRatingService;
    @InjectMocks
    private CreditCardApplicationService applicationService;

    @Test
    void submitsApplicationWithCustomerSnapshotAndInitialHistory() {
        Customer customer = customer(11L);
        ApplicationRequest request = validRequest();
        when(customerRepository.findById(11L)).thenReturn(Optional.of(customer));
        when(applicationRepository.save(any(CreditCardApplication.class))).thenAnswer(invocation -> {
            CreditCardApplication application = invocation.getArgument(0);
            application.setApplicationId(21L);
            return application;
        });

        var response = applicationService.submit(request);

        ArgumentCaptor<CreditCardApplication> captor = ArgumentCaptor.forClass(CreditCardApplication.class);
        verify(applicationRepository).save(captor.capture());
        CreditCardApplication saved = captor.getValue();
        assertEquals(11L, saved.getCustomer().getCustomerId());
        assertEquals("Engineer", saved.getOccupation());
        assertEquals("Example Corp", saved.getCompanyName());
        assertEquals(new BigDecimal("85000.00"), saved.getAnnualSalary());
        assertEquals(2, saved.getExistingCreditCardCount());
        assertEquals(ApplicationStatus.SUBMITTED, response.getStatus());
        assertEquals(21L, response.getApplicationId());
        assertEquals(1, saved.getStatusHistory().size());
        assertEquals(ApplicationStatus.SUBMITTED, saved.getStatusHistory().getFirst().getStatus());
        verify(creditRatingService).calculateForApplication(21L);
    }

    @Test
    void rejectsSubmissionForUnknownCustomer() {
        when(customerRepository.findById(11L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> applicationService.submit(validRequest()));
    }

    @Test
    void statusUpdateChangesCurrentStatusAndAppendsHistory() {
        CreditCardApplication application = application(21L, customer(11L));
        when(applicationRepository.findById(21L)).thenReturn(Optional.of(application));
        when(applicationRepository.save(application)).thenReturn(application);
        ApplicationStatusRequest request = new ApplicationStatusRequest();
        request.setStatus(ApplicationStatus.UNDER_REVIEW);
        request.setNote("Initial review started");

        var response = applicationService.updateStatus(21L, request);

        assertEquals(ApplicationStatus.UNDER_REVIEW, response.getStatus());
        assertEquals(1, application.getStatusHistory().size());
        assertEquals("Initial review started", application.getStatusHistory().getFirst().getNote());
    }

    @Test
    void returnsStoredStatusHistoryInOrder() {
        CreditCardApplication application = application(21L, customer(11L));
        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setHistoryId(31L);
        history.setStatus(ApplicationStatus.SUBMITTED);
        history.setNote("Application submitted");
        when(applicationRepository.findById(21L)).thenReturn(Optional.of(application));
        when(historyRepository.findByApplicationApplicationIdOrderByChangedAtAsc(21L))
                .thenReturn(List.of(history));

        var response = applicationService.getHistory(21L);

        assertEquals(1, response.size());
        assertEquals(ApplicationStatus.SUBMITTED, response.getFirst().getStatus());
    }

    private ApplicationRequest validRequest() {
        ApplicationRequest request = new ApplicationRequest();
        request.setCustomerId(11L);
        request.setOccupation("Engineer");
        request.setDesignation("Senior Engineer");
        request.setCompanyName("Example Corp");
        request.setAnnualSalary(new BigDecimal("85000.00"));
        request.setExistingCreditCardCount(2);
        return request;
    }

    private Customer customer(long id) {
        Customer customer = new Customer();
        customer.setCustomerId(id);
        return customer;
    }

    private CreditCardApplication application(long id, Customer customer) {
        CreditCardApplication application = new CreditCardApplication();
        application.setApplicationId(id);
        application.setCustomer(customer);
        application.setOccupation("Engineer");
        application.setDesignation("Senior Engineer");
        application.setCompanyName("Example Corp");
        application.setAnnualSalary(new BigDecimal("85000.00"));
        application.setExistingCreditCardCount(2);
        application.setStatus(ApplicationStatus.SUBMITTED);
        return application;
    }
}
