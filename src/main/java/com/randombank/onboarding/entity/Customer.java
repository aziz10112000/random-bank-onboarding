package com.randombank.onboarding.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "customers")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 30)
    private String username;

    @Column(nullable = false, length = 64)
    private String password;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false, length = 120)
    private String streetAddress;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 12)
    private String postalCode;

    @Column(nullable = false, length = 2)
    private String countryCode;

    @OneToOne(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY, optional = false)
    private BankAccount bankAccount;

    public void attachAccount(BankAccount account) {
        this.bankAccount = account;
        account.setCustomer(this);
    }
}