package com.airesponse.controller;

import com.airesponse.dto.CustomerRequest;
import com.airesponse.dto.CustomerResponse;
import com.airesponse.enums.CustomerStatus;
import com.airesponse.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService customerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
        return customerService.create(request);
    }

    @GetMapping
    public Page<CustomerResponse> list(@RequestParam(required = false) CustomerStatus status, Pageable pageable) {
        return customerService.list(status, pageable);
    }

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable Long id) {
        return customerService.get(id);
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return customerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        customerService.delete(id);
    }

    @PostMapping("/{id}/opt-out")
    public CustomerResponse optOut(@PathVariable Long id,
                                   @RequestParam(required = false) String reason) {
        return customerService.optOut(id, reason);
    }
}
