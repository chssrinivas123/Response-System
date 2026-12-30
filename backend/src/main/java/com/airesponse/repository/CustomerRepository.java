package com.airesponse.repository;

import com.airesponse.entity.Customer;
import com.airesponse.enums.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmailIgnoreCase(String email);
    Optional<Customer> findByPhone(String phone);
    Optional<Customer> findByExternalId(String externalId);
    Page<Customer> findByStatus(CustomerStatus status, Pageable pageable);
    List<Customer> findByConsentGivenTrueAndStatus(CustomerStatus status);
}
