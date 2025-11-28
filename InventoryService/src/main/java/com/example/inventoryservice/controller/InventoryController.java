package com.example.inventoryservice.controller;

import com.example.inventoryservice.dto.InventoryItemRequest;
import com.example.inventoryservice.dto.InventoryItemResponse;
import com.example.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Slf4j
public class InventoryController {
    
    private final InventoryService inventoryService;
    
    @Value("${server.port}")
    private String serverPort;
    
    // ===== Health Check =====
    
    @GetMapping("/health")
    public String health() {
        log.info("Health check on port: {}", serverPort);
        return "Inventory Service running on port: " + serverPort;
    }
    
    // ===== CRUD Operations =====
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryItemResponse addInventoryItem(@RequestBody InventoryItemRequest request) {
        log.info("Adding inventory item: {} on port: {}", request.getMedicationName(), serverPort);
        return inventoryService.addInventoryItem(request);
    }
    
    @GetMapping("/{id}")
    public InventoryItemResponse getInventoryItem(@PathVariable Long id) {
        log.info("Fetching inventory item by ID: {} on port: {}", id, serverPort);
        return inventoryService.getInventoryItem(id);
    }
    
    @GetMapping
    public List<InventoryItemResponse> getAllInventoryItems() {
        log.info("Fetching all inventory items on port: {}", serverPort);
        return inventoryService.getAllInventoryItems();
    }
    
    // ===== Endpoints for Feign Client =====
    
    @GetMapping("/check/{medicineName}")
    public Boolean isInStock(@PathVariable String medicineName) {
        log.info("Checking stock for: {} on port: {}", medicineName, serverPort);
        return inventoryService.isInStock(medicineName);
    }
    
    @GetMapping("/byName/{medicineName}")
    public InventoryItemResponse getInventoryByName(@PathVariable String medicineName) {
        log.info("Fetching inventory by name: {} on port: {}", medicineName, serverPort);
        return inventoryService.getInventoryByMedicineName(medicineName);
    }
    
    @PutMapping("/{medicineName}")
    public InventoryItemResponse updateInventory(
            @PathVariable String medicineName,
            @RequestParam Integer quantity) {
        log.info("Updating inventory: {} to quantity: {} on port: {}", 
                medicineName, quantity, serverPort);
        return inventoryService.updateQuantityByName(medicineName, quantity);
    }
    
    // ===== Original Endpoint (kept for compatibility) =====
    
    @GetMapping("/check-availability/{medicationId}")
    public boolean checkAvailability(
            @PathVariable String medicationId, 
            @RequestParam int quantity) {
        log.info("Checking availability for medicationId: {} quantity: {} on port: {}", 
                medicationId, quantity, serverPort);
        return inventoryService.isAvailable(medicationId, quantity);
    }
    
    // ===== Additional Utility Endpoints =====
    
    @GetMapping("/low-stock")
    public List<InventoryItemResponse> getLowStockItems() {
        log.info("Fetching low stock items on port: {}", serverPort);
        return inventoryService.getLowStockItems();
    }
    
    @GetMapping("/expiring-soon")
    public List<InventoryItemResponse> getExpiringSoonItems() {
        log.info("Fetching expiring soon items on port: {}", serverPort);
        return inventoryService.getExpiringSoonItems();
    }
}