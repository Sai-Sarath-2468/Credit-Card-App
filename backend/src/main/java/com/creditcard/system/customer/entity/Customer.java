
package com.creditcard.system.customer.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long customerId;

    // Personal Details
    @Column(nullable = false, length = 50)
    private String firstName;

    @Column(length = 50)
    private String middleName;

    @Column(nullable = false, length = 50)
    private String lastName;

    @Column(nullable = false, unique = true, length = 15)
    private String mobileNumber;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    // KYC Details
    @Column(length = 255)
    private String address;

    @Column(length = 10)
    private String pinCode;

    @Column(unique = true, length = 12)
    private String aadhaarNumber;

    @Column(unique = true, length = 10)
    private String panNumber;

    // Assigned by the server when an authenticated demo account is created.
    // Nullable for legacy customer records that predate customer sign-in.
    @Column(name = "owner_ref", unique = true, length = 36, updatable = false)
    private String ownerRef;

    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
