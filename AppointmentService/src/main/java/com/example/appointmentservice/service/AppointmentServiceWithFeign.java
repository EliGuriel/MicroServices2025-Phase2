package com.example.appointmentservice.service;

import com.example.appointmentservice.client.InventoryServiceClient;
import com.example.appointmentservice.client.MedicalServiceClient;
import com.example.appointmentservice.dto.MedicationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentServiceWithFeign {
    
    private final MedicalServiceClient medicalServiceClient;
    private final InventoryServiceClient inventoryServiceClient;
    
    // ===== Health Checks =====
    
    public String checkMedicalServiceHealth() {
        log.info("Checking Medical Service health");
        return medicalServiceClient.healthCheck();
    }
    
    public String checkInventoryServiceHealth() {
        log.info("Checking Inventory Service health");
        return inventoryServiceClient.healthCheck();
    }
    
    // ===== Medical Service Operations =====
    
    public MedicationResponse getMedication(String medicationId) {
        log.info("Fetching medication: {} using Feign", medicationId);
        
        MedicationResponse response = medicalServiceClient.getMedicationById(medicationId);
        
        log.info("Received medication: {}", response);
        return response;
    }
    
    public List<MedicationResponse> getAllMedications() {
        log.info("Fetching all medications using Feign");
        return medicalServiceClient.getAllMedications();
    }
    
    public List<MedicationResponse> getAvailableMedications() {
        log.info("Fetching available medications using Feign");
        return medicalServiceClient.getAvailableMedications();
    }
    
    // ===== Inventory Service Operations =====
    
    public boolean checkInventory(String medicineName) {
        log.info("Checking inventory for: {}", medicineName);
        
        Boolean isInStock = inventoryServiceClient.isInStock(medicineName);
        return Boolean.TRUE.equals(isInStock);
    }
    
    public boolean checkAndReserve(String medicineName, int quantity) {
        log.info("Checking and reserving: {} x{}", medicineName, quantity);
        
        Boolean isInStock = inventoryServiceClient.isInStock(medicineName);
        
        if (Boolean.TRUE.equals(isInStock)) {
            log.info("Medicine {} is in stock", medicineName);
            return true;
        }
        
        log.warn("Medicine {} is NOT in stock", medicineName);
        return false;
    }
    
    public Object getInventory(String medicineName) {
        log.info("Getting inventory for: {}", medicineName);
        return inventoryServiceClient.getInventory(medicineName);
    }
    
    public void updateInventory(String medicineName, int quantity) {
        log.info("Updating inventory: {} to {}", medicineName, quantity);
        inventoryServiceClient.updateInventory(medicineName, quantity);
    }
}