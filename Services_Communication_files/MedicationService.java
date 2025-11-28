package com.example.medicalservice.service;

import com.example.medicalservice.dto.MedicationRequest;
import com.example.medicalservice.dto.MedicationResponse;
import com.example.medicalservice.model.Medication;
import com.example.medicalservice.repository.MedicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MedicationService {
    
    private final MedicationRepository medicationRepository;
    
    public MedicationResponse createMedication(MedicationRequest request) {
        Medication medication = Medication.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .build();
        
        Medication savedMedication = medicationRepository.save(medication);
        
        return MedicationResponse.builder()
                .id(savedMedication.getId())
                .name(savedMedication.getName())
                .description(savedMedication.getDescription())
                .price(savedMedication.getPrice())
                .build();
    }
    
    public List<MedicationResponse> getAllMedications() {
        return medicationRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    // *** הוספנו את המתודה החסרה! ***
    public MedicationResponse getMedicationById(String id) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medication not found with id: " + id));
        
        return mapToResponse(medication);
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
