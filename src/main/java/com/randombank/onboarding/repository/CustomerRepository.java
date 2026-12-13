package com.randombank.onboarding.repository;

import com.randombank.onboarding.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    boolean existsByUsernameIgnoreCase(String username);
    Optional<Customer> findByUsernameIgnoreCase(String username);
}