package com.example.inventoryservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "medical-inventory-service")
public interface InventoryServiceClient {

    @GetMapping("/api/inventory/health")
    String healthCheck();

    @GetMapping("/api/inventory/check/{medicineName}")
    Boolean isInStock(@PathVariable("medicineName") String medicineName);
    
    @GetMapping("/api/inventory/byName/{medicineName}")
    Object getInventory(@PathVariable("medicineName") String medicineName);
    
    @PutMapping("/api/inventory/{medicineName}")
    Object updateInventory(
            @PathVariable("medicineName") String medicineName,
            @RequestParam("quantity") Integer quantity
    );
    
    @GetMapping("/api/inventory/check-availability/{medicationId}")
    Boolean checkAvailability(
            @PathVariable("medicationId") String medicationId,
            @RequestParam("quantity") int quantity
    );
}