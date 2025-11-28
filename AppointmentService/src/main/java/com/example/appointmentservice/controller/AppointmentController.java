package com.example.appointmentservice.controller;

import com.example.appointmentservice.client.MedicalServiceClient;
import com.example.appointmentservice.client.InventoryServiceClient;
import com.example.appointmentservice.dto.AppointmentRequest;
import com.example.appointmentservice.dto.MedicationResponse;
import com.example.appointmentservice.service.AppointmentService;
import com.example.appointmentservice.service.AppointmentServiceWithFeign;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
@Slf4j
public class AppointmentController {
    
    private final MedicalServiceClient medicalServiceClient;
    private final InventoryServiceClient inventoryServiceClient;
    private final AppointmentServiceWithFeign appointmentServiceWithFeign;
    private final AppointmentService appointmentService;
    
    @Value("${server.port}")
    private String serverPort;
    
    // ===== Health Checks =====
    
    @GetMapping("/health")
    public String health() {
        log.info("Health check on port: {}", serverPort);
        return "Appointment Service running on port: " + serverPort;
    }
    
    @GetMapping("/health/all")
    public String healthAll() {
        StringBuilder sb = new StringBuilder();
        
        sb.append("=== System Health Check ===\n");
        sb.append("Appointment Service: ").append(serverPort).append(" - OK\n");
        
        try {
            String medical = medicalServiceClient.healthCheck();
            sb.append("Medical Service: ").append(medical).append(" - OK\n");
        } catch (Exception e) {
            sb.append("Medical Service: DOWN - ").append(e.getMessage()).append("\n");
        }
        
        try {
            String inventory = inventoryServiceClient.healthCheck();
            sb.append("Inventory Service: ").append(inventory).append(" - OK\n");
        } catch (Exception e) {
            sb.append("Inventory Service: DOWN - ").append(e.getMessage()).append("\n");
        }
        
        return sb.toString();
    }
    
    // ===== Load Balancing Tests =====
    
    @GetMapping("/test-loadbalancer")
    public String testLoadBalancer() {
        String response = medicalServiceClient.healthCheck();
        log.info("Response from medical-service: {}", response);
        return response;
    }
    
    @GetMapping("/test-inventory-lb")
    public String testInventoryLoadBalancer() {
        String response = inventoryServiceClient.healthCheck();
        log.info("Response from inventory-service: {}", response);
        return response;
    }
    
    // ===== Appointment Operations =====
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public String placeAppointment(@RequestBody AppointmentRequest request) {
        log.info("Placing appointment with {} medications", 
                request.getAppointmentMedicationsDTOs().size());
        appointmentService.placeAppointment(request);
        return "Appointment placed successfully!";
    }
    
    // ===== Medical Service Operations =====
    
    @GetMapping("/medications/{id}")
    public MedicationResponse getMedication(@PathVariable String id) {
        return appointmentServiceWithFeign.getMedication(id);
    }
    
    @GetMapping("/medications")
    public List<MedicationResponse> getAllMedications() {
        return appointmentServiceWithFeign.getAllMedications();
    }
    
    // ===== Inventory Service Operations =====
    
    @GetMapping("/inventory/check/{medicineName}")
    public Boolean checkInventory(@PathVariable String medicineName) {
        return appointmentServiceWithFeign.checkInventory(medicineName);
    }
    
    @GetMapping("/inventory/{medicineName}")
    public Object getInventory(@PathVariable String medicineName) {
        return inventoryServiceClient.getInventory(medicineName);
    }
}