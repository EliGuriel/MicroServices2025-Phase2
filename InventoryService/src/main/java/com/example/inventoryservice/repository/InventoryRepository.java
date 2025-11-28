package com.example.inventoryservice.repository;

import com.example.inventoryservice.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {
    
    // מציאה לפי medication ID
    Optional<InventoryItem> findByMedicationId(String medicationId);
    
    // מציאה לפי שם תרופה - מחזיר רשימה (מטפל בכפילויות)
    List<InventoryItem> findByMedicationNameIgnoreCase(String medicationName);
    
    // מציאת הרשומה הראשונה לפי שם (אם יש כפילויות)
    Optional<InventoryItem> findFirstByMedicationNameIgnoreCase(String medicationName);
    
    // בדיקה אם קיים לפי שם
    boolean existsByMedicationNameIgnoreCase(String medicationName);
    
    // מציאת פריטים עם מלאי נמוך
    @Query("SELECT i FROM InventoryItem i WHERE i.quantity <= i.minQuantity")
    List<InventoryItem> findLowStockItems();
    
    // מציאת פריטים שפג תוקפם בקרוב
    @Query("SELECT i FROM InventoryItem i WHERE i.expiryDate <= :date")
    List<InventoryItem> findItemsExpiringBefore(@Param("date") LocalDate date);
    
    // חיפוש לפי שם חלקי
    List<InventoryItem> findByMedicationNameContainingIgnoreCase(String name);
}