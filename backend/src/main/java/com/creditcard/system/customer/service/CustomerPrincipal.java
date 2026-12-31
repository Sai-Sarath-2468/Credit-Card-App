package com.creditcard.system.customer.service;

import com.creditcard.system.card.service.CardPrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

public final class CustomerPrincipal implements UserDetails, CardPrincipal {
    @Serial private static final long serialVersionUID = 1L;
    private final long customerId;
    private final String email;
    private final String ownerRef;
    private Instant identityVerifiedAt;

    public CustomerPrincipal(long customerId, String email, String ownerRef, Instant identityVerifiedAt) {
        this.customerId = customerId;
        this.email = email;
        this.ownerRef = ownerRef;
        this.identityVerifiedAt = identityVerifiedAt;
    }

    public long customerId() { return customerId; }
    @Override public String ownerRef() { return ownerRef; }
    @Override public Instant identityVerifiedAt() { return identityVerifiedAt; }
    public void markVerifiedNow() { identityVerifiedAt = Instant.now(); }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(); }
    @Override public String getPassword() { return ""; }
    @Override public String getUsername() { return email; }
}
