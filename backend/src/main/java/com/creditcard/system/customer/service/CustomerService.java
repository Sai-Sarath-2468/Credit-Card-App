
package com.creditcard.system.customer.service;

import com.creditcard.system.customer.dto.CustomerRequest;
import com.creditcard.system.customer.dto.CustomerResponse;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.exception.DuplicateCustomerException;
import com.creditcard.system.customer.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {

        // Check duplicate mobile number
        if (customerRepository.existsByMobileNumber(
                request.getMobileNumber())) {

            throw new DuplicateCustomerException(
                    "Mobile number already registered"
            );
        }

        // Check duplicate email
        if (customerRepository.existsByEmail(
                request.getEmail())) {

            throw new DuplicateCustomerException(
                    "Email already registered"
            );
        }

        // Check duplicate PAN
        if (request.getPanNumber() != null &&
                customerRepository.findByPanNumber(
                        request.getPanNumber()).isPresent()) {

            throw new DuplicateCustomerException(
                    "PAN number already registered"
            );
        }

        // Check duplicate Aadhaar
        if (request.getAadhaarNumber() != null &&
                customerRepository.findByAadhaarNumber(
                        request.getAadhaarNumber()).isPresent()) {

            throw new DuplicateCustomerException(
                    "Aadhaar number already registered"
            );
        }

        // Convert DTO into Entity
        Customer customer = new Customer();

        customer.setFirstName(request.getFirstName());
        customer.setMiddleName(request.getMiddleName());
        customer.setLastName(request.getLastName());
        customer.setMobileNumber(request.getMobileNumber());
        customer.setEmail(request.getEmail());
        customer.setAddress(request.getAddress());
        customer.setPinCode(request.getPinCode());
        customer.setAadhaarNumber(request.getAadhaarNumber());
        customer.setPanNumber(request.getPanNumber());

        // Save customer
        Customer savedCustomer =
                customerRepository.save(customer);

        // Return response DTO
        return mapToResponse(savedCustomer);
    }

    private CustomerResponse mapToResponse(Customer customer) {

        return CustomerResponse.builder()
                .customerId(customer.getCustomerId())
                .firstName(customer.getFirstName())
                .middleName(customer.getMiddleName())
                .lastName(customer.getLastName())
                .mobileNumber(customer.getMobileNumber())
                .email(customer.getEmail())
                .address(customer.getAddress())
                .pinCode(customer.getPinCode())
                .build();
    }
}
