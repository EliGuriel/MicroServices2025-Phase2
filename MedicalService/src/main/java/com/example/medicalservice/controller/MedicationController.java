package com.example.medicalservice.controller;

import com.example.medicalservice.dto.*;
import com.example.medicalservice.service.MedicationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Slf4j
@RequestMapping("/api/medications")
@RequiredArgsConstructor
public class MedicationController {

    private final MedicationService medicationService;

    @Value("${server.port}")
    private String serverPort;

    // ===== Health Check =====
    
    @GetMapping("/health")
    public String health() {
        log.info("Health check on port: {}", serverPort);
        return "Medical Service running on port: " + serverPort;
    }

    // ===== CRUD Operations =====
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicationResponse createMedication(@RequestBody MedicationRequest request) {
        log.info("Creating medication: {} on port: {}", request.getName(), serverPort);
        return medicationService.createMedication(request);
    }

    @GetMapping("/{id}")
    public MedicationResponse getMedicationById(@PathVariable String id) {
        log.info("Fetching medication by ID: {} on port: {}", id, serverPort);
        return medicationService.getMedicationById(id);
    }

    @GetMapping
    public List<MedicationResponse> getAllMedications() {
        log.info("Fetching all medications on port: {}", serverPort);
        return medicationService.getAllMedications();
    }

    @GetMapping("/available")
    public List<MedicationResponse> getAvailableMedications() {
        log.info("Fetching available medications on port: {}", serverPort);
        return medicationService.getAvailableMedications();
    }

    @PutMapping("/{id}")
    public MedicationResponse updateMedication(
            @PathVariable String id,
            @RequestBody MedicationRequest request) {
        log.info("Updating medication: {} on port: {}", id, serverPort);
        return medicationService.updateMedication(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedication(@PathVariable String id) {
        log.info("Deleting medication: {} on port: {}", id, serverPort);
        medicationService.deleteMedication(id);
    }
}