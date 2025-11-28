package com.example.inventoryservice.service;

import com.example.inventoryservice.dto.*;
import com.example.inventoryservice.entity.InventoryItem;
import com.example.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class InventoryService {
    
    private final InventoryRepository inventoryRepository;
    
    // ===== Create =====
    
    public InventoryItemResponse addInventoryItem(InventoryItemRequest request) {
        // בדוק אם כבר קיים פריט עם אותו שם
        if (inventoryRepository.existsByMedicationNameIgnoreCase(request.getMedicationName())) {
            log.warn("Inventory item already exists for: {}", request.getMedicationName());
            throw new RuntimeException("Inventory item already exists for: " + request.getMedicationName());
        }
        
        InventoryItem item = InventoryItem.builder()
                .medicationId(request.getMedicationId())
                .medicationName(request.getMedicationName())
                .quantity(request.getQuantity())
                .minQuantity(request.getMinQuantity())
                .expiryDate(request.getExpiryDate())
                .location(request.getLocation())
                .build();
        
        InventoryItem saved = inventoryRepository.save(item);
        log.info("Added inventory item: {}", saved.getMedicationName());
        
        return mapToResponse(saved);
    }
    
    // ===== Read =====
    
    @Transactional(readOnly = true)
    public InventoryItemResponse getInventoryItem(Long id) {
        InventoryItem item = inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Inventory item not found: " + id));
        return mapToResponse(item);
    }
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getAllInventoryItems() {
        return inventoryRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }
    
    @Transactional(readOnly = true)
    public InventoryItemResponse getInventoryByMedicineName(String medicineName) {
        // משתמש ב-findFirst כדי להימנע מבעיית כפילויות
        InventoryItem item = inventoryRepository
                .findFirstByMedicationNameIgnoreCase(medicineName)
                .orElseThrow(() -> new RuntimeException("Inventory not found for: " + medicineName));
        return mapToResponse(item);
    }
    
    // ===== Stock Checks =====
    
    @Transactional(readOnly = true)
    public boolean isInStock(String medicineName) {
        return inventoryRepository.findFirstByMedicationNameIgnoreCase(medicineName)
                .map(item -> item.getQuantity() > 0)
                .orElse(false);
    }
    
    @Transactional(readOnly = true)
    public boolean isAvailable(String medicationId, int requiredQuantity) {
        return inventoryRepository.findByMedicationId(medicationId)
                .map(item -> item.getQuantity() >= requiredQuantity)
                .orElse(false);
    }
    
    // ===== Update =====
    
    public InventoryItemResponse updateQuantityByName(String medicineName, int newQuantity) {
        // משתמש ב-findFirst כדי להימנע מבעיית כפילויות
        InventoryItem item = inventoryRepository
                .findFirstByMedicationNameIgnoreCase(medicineName)
                .orElseThrow(() -> new RuntimeException("Inventory not found for: " + medicineName));
        
        item.setQuantity(newQuantity);
        InventoryItem updated = inventoryRepository.save(item);
        log.info("Updated inventory for {} to quantity: {}", medicineName, newQuantity);
        
        return mapToResponse(updated);
    }
    
    // ===== Utility Methods =====
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getLowStockItems() {
        return inventoryRepository.findLowStockItems().stream()
                .map(this::mapToResponse)
                .toList();
    }
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getExpiringSoonItems() {
        LocalDate thirtyDaysFromNow = LocalDate.now().plusDays(30);
        return inventoryRepository.findItemsExpiringBefore(thirtyDaysFromNow).stream()
                .map(this::mapToResponse)
                .toList();
    }
    
    // ===== Mapper =====
    
    private InventoryItemResponse mapToResponse(InventoryItem item) {
        boolean lowStock = item.getQuantity() <= item.getMinQuantity();
        boolean expiringSoon = item.getExpiryDate() != null && 
                              item.getExpiryDate().isBefore(LocalDate.now().plusDays(30));
        
        return InventoryItemResponse.builder()
                .id(item.getId())
                .medicationId(item.getMedicationId())
                .medicationName(item.getMedicationName())
                .quantity(item.getQuantity())
                .minQuantity(item.getMinQuantity())
                .expiryDate(item.getExpiryDate())
                .location(item.getLocation())
                .lastUpdated(item.getLastUpdated())
                .lowStock(lowStock)
                .expiringSoon(expiringSoon)
                .build();
    }
}