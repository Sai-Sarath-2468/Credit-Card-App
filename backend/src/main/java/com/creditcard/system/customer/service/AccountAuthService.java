package com.creditcard.system.customer.service;

import com.creditcard.system.application.dto.ApplicationRequest;
import com.creditcard.system.application.dto.ApplicationResponse;
import com.creditcard.system.application.service.CreditCardApplicationService;
import com.creditcard.system.customer.dto.CustomerRequest;
import com.creditcard.system.customer.dto.RegistrationRequest;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.exception.DuplicateCustomerException;
import com.creditcard.system.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountAuthService {
    private final CustomerRepository customers;
    private final CreditCardApplicationService applications;
    private final BCryptPasswordEncoder passwordEncoder;

    @Transactional
    public RegisteredApplication register(RegistrationRequest request) {
        CustomerRequest profile = request.customer();
        String email = profile.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        if (customers.existsByEmail(email) || customers.existsByMobileNumber(profile.getMobileNumber())) {
            throw new DuplicateCustomerException("Email or mobile number already registered");
        }
        Customer customer = new Customer();
        customer.setFirstName(profile.getFirstName());
        customer.setMiddleName(profile.getMiddleName());
        customer.setLastName(profile.getLastName());
        customer.setMobileNumber(profile.getMobileNumber());
        customer.setEmail(email);
        customer.setAddress(profile.getAddress());
        customer.setPinCode(profile.getPinCode());
        customer.setAadhaarNumber(profile.getAadhaarNumber());
        customer.setPanNumber(profile.getPanNumber());
        customer.setOwnerRef(UUID.randomUUID().toString());
        customer.setPasswordHash(passwordEncoder.encode(request.password()));
        Customer saved = customers.saveAndFlush(customer);

        ApplicationRequest application = new ApplicationRequest();
        application.setCustomerId(saved.getCustomerId());
        application.setOccupation(request.occupation());
        application.setDesignation(request.designation());
        application.setCompanyName(request.companyName());
        application.setAnnualSalary(request.annualSalary());
        application.setExistingCreditCardCount(request.existingCreditCardCount());
        ApplicationResponse result = applications.submit(application);
        return new RegisteredApplication(result, principal(saved, Instant.now()));
    }

    @Transactional(readOnly = true)
    public CustomerPrincipal authenticate(String email, String rawPassword) {
        Customer customer = customers.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT)).orElse(null);
        if (customer == null || customer.getPasswordHash() == null || customer.getOwnerRef() == null
                || !passwordEncoder.matches(rawPassword, customer.getPasswordHash())) {
            throw new org.springframework.security.authentication.BadCredentialsException("Email or password is incorrect");
        }
        return principal(customer, Instant.now());
    }

    @Transactional(readOnly = true)
    public CustomerPrincipal verify(long customerId, String rawPassword) {
        Customer customer = customers.findById(customerId)
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Password is incorrect"));
        if (customer.getPasswordHash() == null || !passwordEncoder.matches(rawPassword, customer.getPasswordHash())) {
            throw new org.springframework.security.authentication.BadCredentialsException("Password is incorrect");
        }
        return principal(customer, Instant.now());
    }

    @Transactional(readOnly = true)
    public Customer findById(long id) {
        return customers.findById(id).orElseThrow(() -> new IllegalStateException("Customer account unavailable"));
    }

    private CustomerPrincipal principal(Customer c, Instant verifiedAt) {
        return new CustomerPrincipal(c.getCustomerId(), c.getEmail(), c.getOwnerRef(), verifiedAt);
    }

    public record RegisteredApplication(ApplicationResponse application, CustomerPrincipal principal) {}
}
