package com.creditcard.system.customer.controller;

import com.creditcard.system.customer.dto.CustomerResponse;
import com.creditcard.system.customer.exception.DuplicateCustomerException;
import com.creditcard.system.customer.service.CustomerService;
import com.creditcard.system.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class CustomerControllerTest {

    private CustomerService customerService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        customerService = mock(CustomerService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = standaloneSetup(new CustomerController(customerService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void returnsCreatedAndOmitsKycIdentifiersForValidRequest() throws Exception {
        when(customerService.createCustomer(any())).thenReturn(CustomerResponse.builder()
                .customerId(7L).firstName("Asha").lastName("Rao")
                .mobileNumber("9876543210").email("asha@example.com").build());

        mockMvc.perform(post("/api/customers")
                        .contentType("application/json")
                        .content(validJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(7))
                .andExpect(jsonPath("$.panNumber").doesNotExist())
                .andExpect(jsonPath("$.aadhaarNumber").doesNotExist());
    }

    @Test
    void returnsBadRequestForInvalidFields() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType("application/json")
                        .content("""
                                {"firstName":"", "lastName":"Rao", "mobileNumber":"123",
                                 "email":"bad-email", "panNumber":"bad", "aadhaarNumber":"12"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.mobileNumber").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.panNumber").exists())
                .andExpect(jsonPath("$.errors.aadhaarNumber").exists());
    }

    @Test
    void returnsConflictForDuplicateDetails() throws Exception {
        when(customerService.createCustomer(any()))
                .thenThrow(new DuplicateCustomerException("Email already registered"));

        mockMvc.perform(post("/api/customers")
                        .contentType("application/json")
                        .content(validJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already registered"));
    }

    private String validJson() {
        return """
                {"firstName":"Asha", "lastName":"Rao", "mobileNumber":"9876543210",
                 "email":"asha@example.com", "address":"10 Main Street", "pinCode":"560001",
                 "panNumber":"ABCDE1234F", "aadhaarNumber":"123456789012"}
                """;
    }
}
