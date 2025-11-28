package com.example.appointmentservice.client;

import com.example.appointmentservice.dto.MedicationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

// שם השירות כמו שהוא רשום ב-Eureka
@FeignClient(name = "medical-service")
public interface MedicalServiceClient {
    
    @GetMapping("/api/medications/{id}")
    MedicationResponse getMedicationById(@PathVariable("id") String id);
    
    @GetMapping("/api/medications")
    List<MedicationResponse> getAllMedications();
    
    @GetMapping("/api/medications/available")
    List<MedicationResponse> getAvailableMedications();

    @GetMapping("/api/medications/health")
    String healthCheck();

}