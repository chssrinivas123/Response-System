package com.airesponse.service;

import com.airesponse.dto.CustomerRequest;
import com.airesponse.dto.CustomerResponse;
import com.airesponse.entity.Customer;
import com.airesponse.enums.CustomerStatus;
import com.airesponse.exception.BusinessException;
import com.airesponse.exception.ResourceNotFoundException;
import com.airesponse.mapper.CustomerMapper;
import com.airesponse.repository.CustomerRepository;
import com.airesponse.entity.ConsentHistory;
import com.airesponse.repository.ConsentHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final ConsentHistoryRepository consentHistoryRepository;

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        validateUniqueIdentifiers(request);
        Customer customer = customerMapper.toEntity(request);
        return customerMapper.toResponse(customerRepository.save(customer));
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = findEntity(id);
        validateUniqueIdentifiersForUpdate(id, request);
        boolean previousConsent = customer.isConsentGiven();
        customerMapper.apply(customer, request);
        if (previousConsent != customer.isConsentGiven()) {
            recordConsent(customer, customer.isConsentGiven()
                ? "CONSENT_GRANTED" : "CONSENT_REVOKED", null);
        }
        return customerMapper.toResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(Long id) {
        return customerMapper.toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> list(CustomerStatus status, Pageable pageable) {
        Page<Customer> customers = status == null
            ? customerRepository.findAll(pageable)
            : customerRepository.findByStatus(status, pageable);
        return customers.map(customerMapper::toResponse);
    }

    @Transactional
    public void delete(Long id) {
        Customer customer = findEntity(id);
        customerRepository.delete(customer);
    }

    @Transactional
    public CustomerResponse optOut(Long id, String reason) {
        Customer customer = findEntity(id);
        customer.setConsentGiven(false);
        customer.setConsentAt(null);
        recordConsent(customer, "OPT_OUT", reason);
        return customerMapper.toResponse(customerRepository.save(customer));
    }

    public Customer findEntity(Long id) {
        return customerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
    }

    private void recordConsent(Customer customer, String action, String reason) {
        if (consentHistoryRepository == null) return;
        consentHistoryRepository.save(ConsentHistory.builder()
            .customer(customer)
            .consentGiven(customer.isConsentGiven())
            .action(action)
            .reason(reason)
            .build());
    }

    private void validateUniqueIdentifiers(CustomerRequest request) {
        if (request.email() != null && customerRepository.findByEmailIgnoreCase(request.email()).isPresent()) {
            throw new BusinessException("Email already exists: " + request.email());
        }
        if (request.phone() != null && customerRepository.findByPhone(request.phone()).isPresent()) {
            throw new BusinessException("Phone already exists: " + request.phone());
        }
    }

    private void validateUniqueIdentifiersForUpdate(Long id, CustomerRequest request) {
        if (request.email() != null) {
            customerRepository.findByEmailIgnoreCase(request.email())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new BusinessException("Email already exists: " + request.email()); });
        }
        if (request.phone() != null) {
            customerRepository.findByPhone(request.phone())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new BusinessException("Phone already exists: " + request.phone()); });
        }
    }
}
