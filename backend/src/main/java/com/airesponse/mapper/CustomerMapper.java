package com.airesponse.mapper;

import com.airesponse.dto.CustomerRequest;
import com.airesponse.dto.CustomerResponse;
import com.airesponse.entity.Customer;
import com.airesponse.enums.CustomerStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class CustomerMapper {

    public Customer toEntity(CustomerRequest request) {
        Customer customer = new Customer();
        apply(customer, request);
        return customer;
    }

    public void apply(Customer customer, CustomerRequest request) {
        customer.setExternalId(request.externalId());
        customer.setFirstName(request.firstName().trim());
        customer.setLastName(request.lastName());
        customer.setEmail(normalize(request.email()));
        customer.setPhone(normalize(request.phone()));
        customer.setWhatsappNumber(normalize(request.whatsappNumber()));
        customer.setStatus(request.status() == null ? CustomerStatus.ACTIVE : request.status());
        customer.setPreferredChannel(request.preferredChannel());
        customer.setTags(request.tags());
        customer.setNotes(request.notes());
        customer.setConsentGiven(request.consentGiven());
        customer.setConsentAt(request.consentGiven() ? (customer.getConsentAt() == null ? Instant.now() : customer.getConsentAt()) : null);
    }

    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
            customer.getId(), customer.getExternalId(), customer.getFirstName(), customer.getLastName(),
            customer.getEmail(), customer.getPhone(), customer.getWhatsappNumber(), customer.getStatus(),
            customer.getPreferredChannel(), customer.getTags(), customer.getNotes(), customer.isConsentGiven(),
            customer.getConsentAt(), customer.getCreatedAt(), customer.getUpdatedAt());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
