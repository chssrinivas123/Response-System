package com.airesponse.service;

import com.airesponse.dto.CustomerRequest;
import com.airesponse.entity.Customer;
import com.airesponse.enums.CustomerStatus;
import com.airesponse.mapper.CustomerMapper;
import com.airesponse.repository.CustomerRepository;
import com.airesponse.repository.ConsentHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {
    @Mock
    CustomerRepository customerRepository;
    @Mock
    CustomerMapper customerMapper;
    @Mock
    ConsentHistoryRepository consentHistoryRepository;
    @InjectMocks
    CustomerService customerService;

    @Test
    void createsCustomerFromValidatedRequest() {
        CustomerRequest request = new CustomerRequest(
            "C-1", "Ada", "Lovelace", "ada@example.com", "+15550001111",
            "+15550001111", CustomerStatus.ACTIVE, null, null, null, true);
        Customer entity = Customer.builder().id(1L).firstName("Ada").status(CustomerStatus.ACTIVE).build();

        when(customerRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.empty());
        when(customerRepository.findByPhone("+15550001111")).thenReturn(Optional.empty());
        when(customerMapper.toEntity(request)).thenReturn(entity);
        when(customerRepository.save(entity)).thenReturn(entity);
        when(customerMapper.toResponse(entity)).thenReturn(
            new com.airesponse.dto.CustomerResponse(1L, "C-1", "Ada", "Lovelace",
                "ada@example.com", "+15550001111", "+15550001111", CustomerStatus.ACTIVE,
                null, null, null, true, null, null, null));

        var response = customerService.create(request);

        assertEquals(1L, response.id());
        assertEquals("Ada", response.firstName());
    }

    @Test
    void optOutPreventsCommunicationConsent() {
        Customer customer = Customer.builder()
            .id(1L)
            .firstName("Ada")
            .consentGiven(true)
            .status(CustomerStatus.ACTIVE)
            .build();

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(
            new com.airesponse.dto.CustomerResponse(1L, null, "Ada", null, null, null, null,
                CustomerStatus.ACTIVE, null, null, null, false, null, null, null));

        var response = customerService.optOut(1L, "User requested stop");

        assertFalse(customer.isConsentGiven());
        assertFalse(response.consentGiven());
    }
}
