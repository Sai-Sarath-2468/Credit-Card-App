package com.creditcard.system.customer.service;

import com.creditcard.system.customer.dto.CustomerRequest;
import com.creditcard.system.customer.dto.CustomerResponse;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.exception.DuplicateCustomerException;
import com.creditcard.system.customer.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void createsCustomerAndDoesNotReturnKycIdentifiers() {
        CustomerRequest request = validRequest();
        when(customerRepository.existsByMobileNumber(request.getMobileNumber())).thenReturn(false);
        when(customerRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(customerRepository.findByPanNumber(request.getPanNumber())).thenReturn(java.util.Optional.empty());
        when(customerRepository.findByAadhaarNumber(request.getAadhaarNumber())).thenReturn(java.util.Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer customer = invocation.getArgument(0);
            customer.setCustomerId(7L);
            return customer;
        });

        CustomerResponse response = customerService.createCustomer(request);

        assertEquals(7L, response.getCustomerId());
        assertEquals(request.getEmail(), response.getEmail());
        verify(customerRepository).save(any(Customer.class));
        // CustomerResponse deliberately has no PAN or Aadhaar fields.
    }

    @Test
    void rejectsDuplicateMobileBeforeSaving() {
        CustomerRequest request = validRequest();
        when(customerRepository.existsByMobileNumber(request.getMobileNumber())).thenReturn(true);

        assertThrows(DuplicateCustomerException.class,
                () -> customerService.createCustomer(request));

        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void rejectsDuplicateEmailBeforeSaving() {
        CustomerRequest request = validRequest();
        when(customerRepository.existsByMobileNumber(request.getMobileNumber())).thenReturn(false);
        when(customerRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThrows(DuplicateCustomerException.class,
                () -> customerService.createCustomer(request));

        verify(customerRepository, never()).save(any(Customer.class));
    }

    private CustomerRequest validRequest() {
        CustomerRequest request = new CustomerRequest();
        request.setFirstName("Asha");
        request.setLastName("Rao");
        request.setMobileNumber("9876543210");
        request.setEmail("asha@example.com");
        request.setPanNumber("ABCDE1234F");
        request.setAadhaarNumber("123456789012");
        return request;
    }
}
