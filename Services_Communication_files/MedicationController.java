package com.example.medicalservice.controller;

import com.example.medicalservice.dto.MedicationRequest;
import com.example.medicalservice.dto.MedicationResponse;
import com.example.medicalservice.service.MedicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medications")
@RequiredArgsConstructor
public class MedicationController {
    
    private final MedicationService medicationService;
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicationResponse createMedication(@RequestBody MedicationRequest request) {
        return medicationService.createMedication(request);
    }
    
    @GetMapping
    public List<MedicationResponse> getAllMedications() {
        return medicationService.getAllMedications();
    }
    
    // *** הוספנו את ה-endpoint החסר! ***
    @GetMapping("/{id}")
    public MedicationResponse getMedicationById(@PathVariable String id) {
        return medicationService.getMedicationById(id);
    }
}
