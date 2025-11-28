package com.example.appointmentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "medical-inventory-service")
public interface InventoryServiceClient {

    @GetMapping("/api/inventory/health")
    String healthCheck();

    @GetMapping("/api/inventory/check/{medicineName}")
    Boolean isInStock(@PathVariable("medicineName") String medicineName);
    
    @GetMapping("/api/inventory/{medicineName}")
    Object getInventory(@PathVariable("medicineName") String medicineName);
    
    @PutMapping("/api/inventory/{medicineName}")
    void updateInventory(
            @PathVariable("medicineName") String medicineName,
            @RequestParam("quantity") Integer quantity
    );
}