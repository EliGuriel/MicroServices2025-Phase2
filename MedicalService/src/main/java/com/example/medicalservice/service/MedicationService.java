package com.example.medicalservice.service;

import com.example.medicalservice.dto.*;
import com.example.medicalservice.model.Medication;
import com.example.medicalservice.repository.MedicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MedicationService {

    private final MedicationRepository medicationRepository;

    public MedicationResponse createMedication(MedicationRequest request) {
        Medication medication = Medication.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .available(true) // ברירת מחדל - זמין
                .build();
        
        Medication saved = medicationRepository.save(medication);
        log.info("Created medication with ID: {}", saved.getId());
        
        return mapToResponse(saved);
    }

    public MedicationResponse getMedicationById(String id) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medication not found: " + id));
        
        return mapToResponse(medication);
    }

    public List<MedicationResponse> getAllMedications() {
        return medicationRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<MedicationResponse> getAvailableMedications() {
        return medicationRepository.findByAvailableTrue().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public MedicationResponse updateMedication(String id, MedicationRequest request) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medication not found: " + id));
        
        medication.setName(request.getName());
        medication.setDescription(request.getDescription());
        medication.setPrice(request.getPrice());
        
        Medication updated = medicationRepository.save(medication);
        log.info("Updated medication: {}", id);
        
        return mapToResponse(updated);
    }

    public void deleteMedication(String id) {
        if (!medicationRepository.existsById(id)) {
            throw new RuntimeException("Medication not found: " + id);
        }
        medicationRepository.deleteById(id);
        log.info("Deleted medication: {}", id);
    }

    private MedicationResponse mapToResponse(Medication medication) {
        return MedicationResponse.builder()
                .id(medication.getId())
                .name(medication.getName())
                .description(medication.getDescription())
                .price(medication.getPrice())
                .build();
    }
}