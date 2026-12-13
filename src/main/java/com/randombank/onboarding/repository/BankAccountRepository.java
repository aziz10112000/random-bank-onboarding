package com.randombank.onboarding.repository;

import com.randombank.onboarding.entity.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {
    Optional<BankAccount> findByCustomerUsernameIgnoreCase(String username);
}