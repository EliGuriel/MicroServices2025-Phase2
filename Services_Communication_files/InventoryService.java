package com.example.inventoryservice.service;
import com.example.inventoryservice.dto.*;
import com.example.inventoryservice.entity.InventoryItem;
import com.example.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryService {
    
    private final InventoryRepository inventoryRepository;
    
    public void addInventoryItem(InventoryItemRequest request) {
        InventoryItem item = InventoryItem.builder()
                .medicationId(request.getMedicationId())
                .medicationName(request.getMedicationName())
                .quantity(request.getQuantity())
                .minQuantity(request.getMinQuantity())
                .expiryDate(request.getExpiryDate())
                .location(request.getLocation())
                .build();
        inventoryRepository.save(item);
    }
    
    @Transactional(readOnly = true)
    public boolean isAvailable(String medicationId, int requiredQuantity) {
        return inventoryRepository.findByMedicationId(medicationId)
                .map(item -> item.getQuantity() >= requiredQuantity)
                .orElse(false);
    }
    
    // פונקציה להפחתת מלאי
    public void reduceStock(String medicationId, int quantity) {
        InventoryItem item = inventoryRepository.findByMedicationId(medicationId)
                .orElseThrow(() -> new RuntimeException("Medication not found in inventory: " + medicationId));
        
        if (item.getQuantity() < quantity) {
            throw new RuntimeException("Insufficient stock for medication: " + medicationId + 
                                     ". Available: " + item.getQuantity() + ", Required: " + quantity);
        }
        
        item.setQuantity(item.getQuantity() - quantity);
        inventoryRepository.save(item);
    }
    
    // פונקציה שממפה ל-Response ומחשבת שדות
    public InventoryItemResponse getInventoryItem(Long id) {
         InventoryItem item = inventoryRepository.findById(id).orElseThrow();
         boolean lowStock = item.getQuantity() <= item.getMinQuantity();
         boolean expiringSoon = item.getExpiryDate() != null && 
                               item.getExpiryDate().isBefore(LocalDate.now().plusDays(30));
         
         return InventoryItemResponse.builder()
                .id(item.getId())
                .medicationName(item.getMedicationName())
                .quantity(item.getQuantity())
                .lowStock(lowStock) // שדה מחושב
                .expiringSoon(expiringSoon) // שדה מחושב
                .build();
    }
}
