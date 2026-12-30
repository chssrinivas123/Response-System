package com.airesponse.service;

import com.airesponse.dto.CustomerRequest;
import com.airesponse.dto.ImportJobResponse;
import com.airesponse.entity.Customer;
import com.airesponse.entity.ImportJob;
import com.airesponse.enums.CustomerStatus;
import com.airesponse.enums.ImportStatus;
import com.airesponse.exception.BusinessException;
import com.airesponse.repository.CustomerRepository;
import com.airesponse.repository.ImportJobRepository;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CustomerImportService {
    private final CustomerRepository customerRepository;
    private final ImportJobRepository importJobRepository;

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    @Transactional
    public ImportJobResponse importFile(MultipartFile file) {
        String fileName = Objects.requireNonNull(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        if (!fileName.endsWith(".csv") && !fileName.endsWith(".xlsx")) {
            throw new BusinessException("Only CSV and XLSX files are supported");
        }

        ImportJob job = ImportJob.builder()
            .fileName(fileName)
            .fileType(fileName.substring(fileName.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT))
            .status(ImportStatus.PROCESSING)
            .build();
        job = importJobRepository.save(job);

        int total = 0;
        int imported = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();

        try {
            byte[] content = file.getBytes();
            saveUpload(fileName, content);
            List<Map<String, String>> rows = fileName.endsWith(".csv")
                ? parseCsv(content)
                : parseXlsx(content);
            total = rows.size();

            for (int i = 0; i < rows.size(); i++) {
                Map<String, String> row = rows.get(i);
                try {
                    upsertRow(row);
                    imported++;
                } catch (Exception exception) {
                    failed++;
                    if (errors.size() < 20) {
                        errors.add("Row " + (i + 2) + ": " + exception.getMessage());
                    }
                }
            }
            job.setStatus(failed == total && total > 0 ? ImportStatus.FAILED : ImportStatus.COMPLETED);
        } catch (Exception exception) {
            job.setStatus(ImportStatus.FAILED);
            errors.add(exception.getMessage());
        }

        job.setTotalRecords(total);
        job.setImportedRecords(imported);
        job.setFailedRecords(failed);
        job.setErrorSummary(errors.isEmpty() ? null : String.join("; ", errors));
        importJobRepository.save(job);
        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public ImportJobResponse get(Long id) {
        ImportJob job = importJobRepository.findById(id)
            .orElseThrow(() -> new com.airesponse.exception.ResourceNotFoundException("Import job not found: " + id));
        return toResponse(job);
    }

    private void saveUpload(String fileName, byte[] content) throws IOException {
        Path directory = Paths.get(uploadDir);
        Files.createDirectories(directory);
        String uniqueName = UUID.randomUUID() + "-" + Paths.get(fileName).getFileName();
        Files.copy(new ByteArrayInputStream(content), directory.resolve(uniqueName), StandardCopyOption.REPLACE_EXISTING);
    }

    private List<Map<String, String>> parseCsv(byte[] content) throws IOException, CsvValidationException {
        try (com.opencsv.CSVReader reader = new CSVReaderBuilder(
            new InputStreamReader(new ByteArrayInputStream(content), StandardCharsets.UTF_8)).build()) {
            String[] headers = reader.readNext();
            if (headers == null) return List.of();
            String[] row;
            List<Map<String, String>> records = new ArrayList<>();
            while ((row = reader.readNext()) != null) {
                Map<String, String> record = new HashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    record.put(normalizeHeader(headers[i]), i < row.length ? row[i].trim() : "");
                }
                records.add(record);
            }
            return records;
        }
    }

    private List<Map<String, String>> parseXlsx(byte[] content) throws IOException {
        List<Map<String, String>> records = new ArrayList<>();
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() == 0) return records;
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return records;
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, String> record = new HashMap<>();
                for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                    record.put(normalizeHeader(headerRow.getCell(c) == null ? "" : headerRow.getCell(c).toString()),
                        row.getCell(c) == null ? "" : row.getCell(c).toString().trim());
                }
                records.add(record);
            }
        }
        return records;
    }

    private void upsertRow(Map<String, String> row) {
        String firstName = value(row, "first_name", "firstname", "first name", "name");
        if (firstName.isBlank()) throw new BusinessException("First name is required");
        String externalId = value(row, "external_id", "externalid", "id");
        String email = value(row, "email").isBlank() ? null : value(row, "email");
        String phone = value(row, "phone", "mobile", "telephone").isBlank()
            ? null : value(row, "phone", "mobile", "telephone");

        Customer customer = null;
        if (!externalId.isBlank()) customer = customerRepository.findByExternalId(externalId).orElse(null);
        if (customer == null && email != null) customer = customerRepository.findByEmailIgnoreCase(email).orElse(null);
        if (customer == null && phone != null) customer = customerRepository.findByPhone(phone).orElse(null);
        if (customer == null) customer = new Customer();

        customer.setExternalId(externalId.isBlank() ? null : externalId);
        customer.setFirstName(firstName);
        customer.setLastName(value(row, "last_name", "lastname", "last name"));
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setWhatsappNumber(value(row, "whatsapp", "whatsapp_number").isBlank()
            ? null : value(row, "whatsapp", "whatsapp_number"));
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setConsentGiven(Boolean.parseBoolean(value(row, "consent_given", "consent")));
        customer.setConsentAt(customer.isConsentGiven() ? InstantNowOrExisting(customer) : null);
        customer.setTags(value(row, "tags"));
        customer.setNotes(value(row, "notes"));
        customerRepository.save(customer);
    }

    private java.time.Instant InstantNowOrExisting(Customer customer) {
        return customer.getConsentAt() == null ? java.time.Instant.now() : customer.getConsentAt();
    }

    private String value(Map<String, String> row, String... keys) {
        for (String key : keys) {
            String value = row.get(normalizeHeader(key));
            if (value != null && !value.isBlank()) return value;
        }
        return "";
    }

    private String normalizeHeader(String header) {
        return header == null ? "" : header.trim().toLowerCase(Locale.ROOT)
            .replace(' ', '_').replace('-', '_');
    }

    private ImportJobResponse toResponse(ImportJob job) {
        return new ImportJobResponse(job.getId(), job.getFileName(), job.getFileType(), job.getStatus(),
            job.getTotalRecords(), job.getImportedRecords(), job.getFailedRecords(), job.getErrorSummary(),
            job.getCreatedAt(), job.getUpdatedAt());
    }
}
