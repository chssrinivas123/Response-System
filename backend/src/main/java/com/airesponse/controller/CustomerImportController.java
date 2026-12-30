package com.airesponse.controller;

import com.airesponse.dto.ImportJobResponse;
import com.airesponse.service.CustomerImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/customer-imports")
@RequiredArgsConstructor
public class CustomerImportController {
    private final CustomerImportService importService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ImportJobResponse importCustomers(@RequestParam("file") MultipartFile file) {
        return importService.importFile(file);
    }

    @GetMapping("/{id}")
    public ImportJobResponse get(@PathVariable Long id) {
        return importService.get(id);
    }
}
