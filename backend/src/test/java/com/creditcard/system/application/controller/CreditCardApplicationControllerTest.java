package com.creditcard.system.application.controller;

import com.creditcard.system.application.dto.ApplicationResponse;
import com.creditcard.system.application.entity.ApplicationStatus;
import com.creditcard.system.application.exception.ResourceNotFoundException;
import com.creditcard.system.application.service.CreditCardApplicationService;
import com.creditcard.system.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class CreditCardApplicationControllerTest {

    private CreditCardApplicationService applicationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        applicationService = mock(CreditCardApplicationService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = standaloneSetup(new CreditCardApplicationController(applicationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void submitsValidApplicationAndReturnsCreated() throws Exception {
        when(applicationService.submit(any())).thenReturn(ApplicationResponse.builder()
                .applicationId(21L).customerId(11L).occupation("Engineer")
                .designation("Senior Engineer").companyName("Example Corp")
                .annualSalary(new BigDecimal("85000.00")).existingCreditCardCount(2)
                .status(ApplicationStatus.SUBMITTED).build());

        mockMvc.perform(post("/api/applications")
                        .contentType("application/json").content(validJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").value(21))
                .andExpect(jsonPath("$.customerId").value(11))
                .andExpect(jsonPath("$.existingCreditCardCount").value(2))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void returnsBadRequestForIncompleteOrInvalidApplication() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .contentType("application/json")
                        .content("{\"customerId\":0,\"occupation\":\"\",\"designation\":\"\",\"companyName\":\"\",\"annualSalary\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.occupation").exists())
                .andExpect(jsonPath("$.errors.annualSalary").exists())
                .andExpect(jsonPath("$.errors.existingCreditCardCount").exists());
    }

    @Test
    void rejectsNegativeExistingCardCountAtTheBoundary() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .contentType("application/json")
                        .content("{\"customerId\":11,\"occupation\":\"Engineer\",\"designation\":\"Engineer\",\"companyName\":\"Example Corp\",\"annualSalary\":85000,\"existingCreditCardCount\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.existingCreditCardCount").exists());
    }

    @Test
    void returnsNotFoundWhenApplicationDoesNotExist() throws Exception {
        when(applicationService.getById(21L))
                .thenThrow(new ResourceNotFoundException("Application not found: 21"));

        mockMvc.perform(get("/api/applications/21"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Application not found: 21"));
    }

    @Test
    void statusRequestIsValidatedAndDelegated() throws Exception {
        when(applicationService.updateStatus(eq(21L), any())).thenReturn(ApplicationResponse.builder()
                .applicationId(21L).customerId(11L).status(ApplicationStatus.APPROVED).build());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/applications/21/status")
                        .contentType("application/json")
                        .content("{\"status\":\"APPROVED\",\"note\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    private String validJson() {
        return """
                {"customerId":11,"occupation":"Engineer","designation":"Senior Engineer",
                 "companyName":"Example Corp","annualSalary":85000.00,"existingCreditCardCount":2}
                """;
    }
}
