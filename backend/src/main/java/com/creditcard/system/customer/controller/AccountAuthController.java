package com.creditcard.system.customer.controller;

import com.creditcard.system.application.dto.ApplicationResponse;
import com.creditcard.system.customer.dto.LoginRequest;
import com.creditcard.system.customer.dto.RegistrationRequest;
import com.creditcard.system.customer.dto.SessionResponse;
import com.creditcard.system.customer.dto.VerifyRequest;
import com.creditcard.system.customer.entity.Customer;
import com.creditcard.system.customer.service.AccountAuthService;
import com.creditcard.system.customer.service.CustomerPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AccountAuthController {
    private final AccountAuthService auth;
    private final HttpSessionSecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse register(@Valid @RequestBody RegistrationRequest request,
                                        HttpServletRequest servletRequest, HttpServletResponse response) {
        var result = auth.register(request);
        authenticate(result.principal(), servletRequest, response);
        return result.application();
    }

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest request,
                                 HttpServletRequest servletRequest, HttpServletResponse response) {
        CustomerPrincipal principal = auth.authenticate(request.email(), request.password());
        authenticate(principal, servletRequest, response);
        return session(principal);
    }

    @GetMapping("/session")
    public SessionResponse session() {
        return session(current());
    }

    @PostMapping("/verify")
    public SessionResponse verify(@Valid @RequestBody VerifyRequest request,
                                  HttpServletRequest servletRequest, HttpServletResponse response) {
        CustomerPrincipal verified = auth.verify(current().customerId(), request.password());
        authenticate(verified, servletRequest, response);
        return session(verified);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        contexts.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
    }

    private void authenticate(CustomerPrincipal principal, HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, "", principal.getAuthorities());
        if (request.getSession(false) != null) request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
    }

    private CustomerPrincipal current() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomerPrincipal principal)) {
            throw new org.springframework.security.access.AccessDeniedException("Customer sign-in required");
        }
        return principal;
    }

    private SessionResponse session(CustomerPrincipal principal) {
        Customer customer = auth.findById(principal.customerId());
        return new SessionResponse(customer.getCustomerId(), customer.getEmail(), customer.getFirstName());
    }
}
