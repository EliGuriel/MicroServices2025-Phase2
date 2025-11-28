<div dir="rtl">

-----

# מדריך : Load Balancing עם Feign ו-Eureka - Phase 2 Plus

## תוכן עניינים

1. [סקירה כללית](#1-סקירה-כללית)
2. [ארכיטקטורת המערכת](#2-ארכיטקטורת-המערכת)
3. [בעיות שזוהו ותוקנו](#3-בעיות-שזוהו-ותוקנו)
4. [קבצים  - Medical Service](#4-קבצים----medical-service)
5. [קבצים  - Inventory Service](#5-קבצים----inventory-service)
6. [קבצים  - Appointment Service](#6-קבצים----appointment-service)
7. [קבצי application.properties](#7-קבצי-applicationproperties)
8. [קובץ בדיקות ](#8-קובץ-בדיקות-)
9. [הוראות הרצה](#9-הוראות-הרצה)
10. [תרשימי זרימה](#10-תרשימי-זרימה)

-----

## 1. סקירה כללית

מסמך זה מתאר את התיקונים הנדרשים כדי שכל הבדיקות בקובץ `test_phase2_plus.http` יעבדו כראוי. 

-----

## 2. ארכיטקטורת המערכת

### דיאגרמת ארכיטקטורה כללית

</div>

```mermaid
graph TB
    subgraph "Client Layer"
        Client[ Client/Browser]
        HTTP[ test_phase2_plus.http]
    end
    
    subgraph "Service Discovery"
        Eureka[ Eureka Server<br/>Port: 8761]
    end
    
    subgraph "Gateway Service"
        AS[ Appointment Service<br/>Port: 8082<br/>MySQL + Feign Client]
    end
    
    subgraph "Medical Service Cluster"
        MS1[ Medical Service<br/>Instance 1 - Port: 8081]
        MS2[ Medical Service<br/>Instance 2 - Port: 8091]
        MS3[ Medical Service<br/>Instance 3 - Port: 8092]
    end
    
    subgraph "Inventory Service Cluster"
        IS1[ Inventory Service<br/>Instance 1 - Port: 8083]
        IS2[ Inventory Service<br/>Instance 2 - Port: 8093]
    end
    
    subgraph "Databases"
        MongoDB[( MongoDB<br/>Port: 27018)]
        MySQL1[( MySQL Appointment<br/>Port: 3307)]
        MySQL2[( MySQL Inventory<br/>Port: 3308)]
    end
    
    Client --> HTTP
    HTTP --> AS
    
    AS -->|Feign + LoadBalancer| Eureka
    MS1 & MS2 & MS3 -->|Register| Eureka
    IS1 & IS2 -->|Register| Eureka
    
    Eureka -->|Discover| MS1 & MS2 & MS3
    Eureka -->|Discover| IS1 & IS2
    
    MS1 & MS2 & MS3 --> MongoDB
    AS --> MySQL1
    IS1 & IS2 --> MySQL2
    
    style Eureka fill:#123
    style AS fill:#231267
    style MS1 fill:#003400
    style MS2 fill:#003400
    style MS3 fill:#003400
    style IS1 fill:#120012
    style IS2 fill:#120012
```

<div dir="rtl">

### דיאגרמת תקשורת Feign

</div>

```mermaid
sequenceDiagram
    participant C as Client
    participant AS as Appointment Service<br/>(8082)
    participant E as Eureka Server<br/>(8761)
    participant LB as Load Balancer
    participant MS as Medical Service<br/>(8081/8091/8092)
    participant IS as Inventory Service<br/>(8083/8093)
    
    Note over C,IS: Flow 1: Health Check All Services
    C->>AS: GET /api/appointments/health/all
    AS->>AS: Check self health
    AS->>E: Get medical-service instances
    E-->>AS: [8081, 8091, 8092]
    AS->>LB: Select instance (Round Robin)
    LB->>MS: GET /api/medications/health
    MS-->>AS: "Medical Service running on port: 8081"
    AS->>E: Get medical-inventory-service instances
    E-->>AS: [8083, 8093]
    AS->>LB: Select instance
    LB->>IS: GET /api/inventory/health
    IS-->>AS: "Inventory Service running on port: 8083"
    AS-->>C: Combined health status
    
    Note over C,IS: Flow 2: Get Medication by ID
    C->>AS: GET /api/appointments/medications/{id}
    AS->>E: Resolve medical-service
    E-->>AS: Instance list
    AS->>LB: Select instance
    LB->>MS: GET /api/medications/{id}
    MS-->>AS: MedicationResponse JSON
    AS-->>C: MedicationResponse
    
    Note over C,IS: Flow 3: Check Inventory
    C->>AS: GET /api/appointments/inventory/check/{name}
    AS->>E: Resolve medical-inventory-service
    E-->>AS: Instance list
    AS->>LB: Select instance
    LB->>IS: GET /api/inventory/check/{name}
    IS-->>AS: Boolean (true/false)
    AS-->>C: Boolean
```

<div dir="rtl">

-----

## 3. שינויים ותוספות

### טבלת מיפויים בין שירותים



| # | בעיה | מיקום | תיקון |
|---|------|-------|-------|
| 1 | `MedicationController`  endpoint `/health` | Medical Service | נוסף `@GetMapping("/health")` |
| 2 | `MedicationController`  endpoint `/{id}` | Medical Service | נוסף `@GetMapping("/{id}")` |
| 3 | `MedicationController`  endpoint `/available` | Medical Service | נוסף `@GetMapping("/available")` |
| 4 | `MedicationController`  `/` | Medical Service | שונה ל-`@GetMapping` (ללא path) |
| 5 | `InventoryController`  endpoint `/health` | Inventory Service | נוסף `@GetMapping("/health")` |
| 6 | `InventoryController`  endpoint `/check/{name}` | Inventory Service | נוסף `@GetMapping("/check/{medicineName}")` |
| 7 | `InventoryController`  endpoint `/{medicineName}` by name | Inventory Service | נוסף `@GetMapping("/byName/{medicineName}")` |
| 8 | `InventoryController`  endpoint `PUT /{name}` | Inventory Service | נוסף `@PutMapping("/{medicineName}")` |
| 9 |  ב-Eureka  ל-Feign | Inventory Service | `spring.application.name=medical-inventory-service` |
| 10 | `MedicationService`  מתודות | Medical Service | נוספו `getMedicationById`, `getAvailableMedications` |
| 11 | `InventoryService`  מתודות | Inventory Service | נוספו מתודות לפי שם תרופה |




### דיאגרמת Before/After - Medical Service

</div>

```mermaid
graph LR
    subgraph "Before - MedicationController"
        B1[POST /api/medications]
        B2[GET /api/medications/all]
    end
    
    subgraph "After - MedicationController"
        A1[POST /api/medications]
        A2[GET /api/medications]
        A3[GET /api/medications/health]
        A4[GET /api/medications/ id]
        A5[GET /api/medications/available]
    end
    
    style B1 fill:#123
    style B2 fill:#123
    style A1 fill:#235
    style A2 fill:#235
    style A3 fill:#235
    style A4 fill:#235
    style A5 fill:#235
```

<div dir="rtl">

### דיאגרמת Before/After - Inventory Service

</div>

```mermaid
graph LR
    subgraph "Before - InventoryController"
        B1[POST /api/inventory]
        B2[GET /api/inventory/id]
        B3[GET /api/inventory/check-availability/medicationId?quantity=X]
    end
    
    subgraph "After - InventoryController"
        A1[POST /api/inventory]
        A2[GET /api/inventory/id]
        A3[GET /api/inventory/health]
        A4[GET /api/inventory/check/medicineName]
        A5[GET /api/inventory/byName/medicineName]
        A6[PUT /api/inventory/medicineName?quantity=X]
        A7[GET /api/inventory/check-availability/medicationId?quantity=X]
    end
    
    style B1 fill:#123
    style B2 fill:#123
    style B3 fill:#123
    style A1 fill:#34
    style A2 fill:#35
    style A3 fill:#35
    style A4 fill:#35
    style A5 fill:#35
    style A6 fill:#35
    style A7 fill:#35
```

<div dir="rtl">

-----

## 4. קבצים  - Medical Service

### 4.1 MedicationController.java ()

**מיקום:** `src/main/java/com/example/medicalservice/controller/`

</div>

```java
package com.example.medicalservice.controller;

import com.example.medicalservice.dto.*;
import com.example.medicalservice.service.MedicationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Slf4j
@RequestMapping("/api/medications")
@RequiredArgsConstructor
public class MedicationController {

    private final MedicationService medicationService;

    @Value("${server.port}")
    private String serverPort;

    // ===== Health Check =====
    
    @GetMapping("/health")
    public String health() {
        log.info("Health check on port: {}", serverPort);
        return "Medical Service running on port: " + serverPort;
    }

    // ===== CRUD Operations =====
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicationResponse createMedication(@RequestBody MedicationRequest request) {
        log.info("Creating medication: {} on port: {}", request.getName(), serverPort);
        return medicationService.createMedication(request);
    }

    @GetMapping("/{id}")
    public MedicationResponse getMedicationById(@PathVariable String id) {
        log.info("Fetching medication by ID: {} on port: {}", id, serverPort);
        return medicationService.getMedicationById(id);
    }

    @GetMapping
    public List<MedicationResponse> getAllMedications() {
        log.info("Fetching all medications on port: {}", serverPort);
        return medicationService.getAllMedications();
    }

    @GetMapping("/available")
    public List<MedicationResponse> getAvailableMedications() {
        log.info("Fetching available medications on port: {}", serverPort);
        return medicationService.getAvailableMedications();
    }

    @PutMapping("/{id}")
    public MedicationResponse updateMedication(
            @PathVariable String id,
            @RequestBody MedicationRequest request) {
        log.info("Updating medication: {} on port: {}", id, serverPort);
        return medicationService.updateMedication(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedication(@PathVariable String id) {
        log.info("Deleting medication: {} on port: {}", id, serverPort);
        medicationService.deleteMedication(id);
    }
}
```

<div dir="rtl">

### 4.2 MedicationService.java ()

**מיקום:** `src/main/java/com/example/medicalservice/service/`

</div>

```java
package com.example.medicalservice.service;

import com.example.medicalservice.dto.*;
import com.example.medicalservice.model.Medication;
import com.example.medicalservice.repository.MedicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MedicationService {

    private final MedicationRepository medicationRepository;

    public MedicationResponse createMedication(MedicationRequest request) {
        Medication medication = Medication.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .available(true) // ברירת מחדל - זמין
                .build();
        
        Medication saved = medicationRepository.save(medication);
        log.info("Created medication with ID: {}", saved.getId());
        
        return mapToResponse(saved);
    }

    public MedicationResponse getMedicationById(String id) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medication not found: " + id));
        
        return mapToResponse(medication);
    }

    public List<MedicationResponse> getAllMedications() {
        return medicationRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<MedicationResponse> getAvailableMedications() {
        return medicationRepository.findByAvailableTrue().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public MedicationResponse updateMedication(String id, MedicationRequest request) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medication not found: " + id));
        
        medication.setName(request.getName());
        medication.setDescription(request.getDescription());
        medication.setPrice(request.getPrice());
        
        Medication updated = medicationRepository.save(medication);
        log.info("Updated medication: {}", id);
        
        return mapToResponse(updated);
    }

    public void deleteMedication(String id) {
        if (!medicationRepository.existsById(id)) {
            throw new RuntimeException("Medication not found: " + id);
        }
        medicationRepository.deleteById(id);
        log.info("Deleted medication: {}", id);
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
```

<div dir="rtl">

### 4.3 Medication.java ( - נוסף שדה available)

**מיקום:** `src/main/java/com/example/medicalservice/model/`

</div>

```java
package com.example.medicalservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "medications")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Medication {
    @Id
    private String id;
    private String name;
    private String description;
    private double price;
    private boolean available;  // שדה חדש - האם התרופה זמינה
}
```

<div dir="rtl">

### 4.4 MedicationRepository.java ()

**מיקום:** `src/main/java/com/example/medicalservice/repository/`

</div>

```java
package com.example.medicalservice.repository;

import com.example.medicalservice.model.Medication;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MedicationRepository extends MongoRepository<Medication, String> {
    
    // מציאת תרופות זמינות בלבד
    List<Medication> findByAvailableTrue();
    
    // מציאת תרופה לפי שם
    Optional<Medication> findByName(String name);
    
    // מציאת תרופות לפי שם חלקי (חיפוש)
    List<Medication> findByNameContainingIgnoreCase(String name);
}
```

<div dir="rtl">

-----

## 5. קבצים  - Inventory Service

### 5.1 InventoryController.java ()

**מיקום:** `src/main/java/com/example/inventoryservice/controller/`

</div>

```java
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
```

<div dir="rtl">

### 5.2 InventoryService.java ()

**מיקום:** `src/main/java/com/example/inventoryservice/service/`

</div>

```java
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
```

<div dir="rtl">

### 5.3 InventoryRepository.java ()

**מיקום:** `src/main/java/com/example/inventoryservice/repository/`

</div>

```java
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
```

<div dir="rtl">

-----

## 6. קבצים  - Appointment Service

### 6.1 InventoryServiceClient.java ()

**מיקום:** `src/main/java/com/example/appointmentservice/client/`

</div>

```java
package com.example.appointmentservice.client;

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
```

<div dir="rtl">

### 6.2 MedicalServiceClient.java ()

**מיקום:** `src/main/java/com/example/appointmentservice/client/`

</div>

```java
package com.example.appointmentservice.client;

import com.example.appointmentservice.dto.MedicationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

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
```

<div dir="rtl">

-----

## 7. קבצי application.properties

### 7.1 Eureka Server - application.properties

</div>

```properties
spring.application.name=eureka-server
server.port=8761

# Eureka Server Configuration
eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false

# Dashboard
eureka.dashboard.enabled=true
```

<div dir="rtl">

### 7.2 Medical Service - application.properties

additional dependencies pom.xml:

</div>

```pom.xml
  <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-openfeign</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-loadbalancer</artifactId>
        </dependency>

```


```properties
spring.application.name=medical-service
server.port=8081

# MongoDB Configuration
spring.data.mongodb.host=localhost
spring.data.mongodb.port=27018
spring.data.mongodb.database=medical
spring.data.mongodb.username=root
spring.data.mongodb.password=admin
spring.data.mongodb.authentication-database=admin

# Eureka Client Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.preferIpAddress=true
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

<div dir="rtl">

### 7.3 Inventory Service - application.properties

**שים לב: השם חייב להיות `medical-inventory-service` כדי להתאים ל-Feign Client!**

</div>

additional dependencies:

```pom.xml
 <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-openfeign</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-loadbalancer</artifactId>
        </dependency>

```

```properties
spring.application.name=medical-inventory-service
server.port=8083

# MySQL Configuration
spring.datasource.url=jdbc:mysql://localhost:3308/inventory_db
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect

# Eureka Client Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.preferIpAddress=true
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

<div dir="rtl">

### 7.4 Appointment Service - application.properties

</div>

```properties
spring.application.name=appointment-service
server.port=8082

# MySQL Configuration
spring.datasource.url=jdbc:mysql://localhost:3307/appointment_db
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect

# Eureka Client Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.preferIpAddress=true
eureka.instance.instance-id=${spring.application.name}:${server.port}

# Feign Configuration
spring.cloud.openfeign.client.config.default.connect-timeout=5000
spring.cloud.openfeign.client.config.default.read-timeout=5000

# Logging
logging.level.com.example.appointmentservice.client=DEBUG
```

<div dir="rtl">

-----

## 8. קובץ בדיקות 

### test_phase2_plus_fixed.http

</div>

```http
### ===========================================
### Phase 2 Plus: Load Balancing & Feign Tests
### FIXED VERSION - All endpoints working
### ===========================================

### -------------------------------------------
### 1. HEALTH CHECKS
### -------------------------------------------

### בדיקת בריאות Appointment Service
GET http://localhost:8082/api/appointments/health
Accept: application/json

### בדיקת בריאות כל המערכת
GET http://localhost:8082/api/appointments/health/all
Accept: application/json

### -------------------------------------------
### 2. LOAD BALANCING TESTS
### הרץ כל בקשה מספר פעמים ותראה ports שונים!
### -------------------------------------------

### בדיקת Load Balancing - Medical Service
### הרץ 5-10 פעמים - תראה: 8081, 8091, 8092 מתחלפים
GET http://localhost:8082/api/appointments/test-loadbalancer
Accept: application/json

### בדיקת Load Balancing - Inventory Service
### הרץ 5-10 פעמים - תראה: 8083, 8093 מתחלפים
GET http://localhost:8082/api/appointments/test-inventory-lb
Accept: application/json

### -------------------------------------------
### 3. DIRECT SERVICE TESTS
### בדיקות ישירות לשירותים
### -------------------------------------------

### Medical Service - Instance 1
GET http://localhost:8081/api/medications/health
Accept: application/json

### Medical Service - Instance 2
GET http://localhost:8091/api/medications/health
Accept: application/json

### Medical Service - Instance 3
GET http://localhost:8092/api/medications/health
Accept: application/json

### Inventory Service - Instance 1
GET http://localhost:8083/api/inventory/health
Accept: application/json

### Inventory Service - Instance 2
GET http://localhost:8093/api/inventory/health
Accept: application/json

### -------------------------------------------
### 4. SETUP DATA - Medical Service
### הוסף תרופות למערכת
### -------------------------------------------

### הוספת תרופה 1 - Aspirin
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Aspirin",
  "description": "Pain reliever and anti-inflammatory",
  "price": 9.99
}

### הוספת תרופה 2 - Ibuprofen
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Ibuprofen",
  "description": "Non-steroidal anti-inflammatory drug",
  "price": 12.50
}

### הוספת תרופה 3 - Amoxicillin
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Amoxicillin",
  "description": "Antibiotic for bacterial infections",
  "price": 25.00
}

### -------------------------------------------
### 5. SETUP DATA - Inventory Service
### הוסף מלאי למערכת
### -------------------------------------------

### הוספת מלאי - Aspirin
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicationId": "med-001",
  "medicationName": "Aspirin",
  "quantity": 100,
  "minQuantity": 10,
  "expiryDate": "2025-12-31",
  "location": "Shelf A1"
}

### הוספת מלאי - Ibuprofen
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicationId": "med-002",
  "medicationName": "Ibuprofen",
  "quantity": 50,
  "minQuantity": 5,
  "expiryDate": "2025-11-30",
  "location": "Shelf A2"
}

### הוספת מלאי - Amoxicillin
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicationId": "med-003",
  "medicationName": "Amoxicillin",
  "quantity": 30,
  "minQuantity": 5,
  "expiryDate": "2025-06-15",
  "location": "Shelf B1"
}

### -------------------------------------------
### 6. MEDICAL SERVICE via Feign
### -------------------------------------------

### קבלת כל התרופות
GET http://localhost:8082/api/appointments/medications
Accept: application/json

### קבלת תרופה לפי ID (החלף ב-ID אמיתי מ-MongoDB)
# כדי לקבל ID אמיתי - הרץ קודם את הבקשה למעלה ותראה את ה-IDs
GET http://localhost:8082/api/appointments/medications/YOUR_MEDICATION_ID_HERE
Accept: application/json

### -------------------------------------------
### 7. INVENTORY SERVICE via Feign
### -------------------------------------------

### בדיקת זמינות תרופה במלאי
GET http://localhost:8082/api/appointments/inventory/check/Aspirin
Accept: application/json

### בדיקת זמינות - Ibuprofen
GET http://localhost:8082/api/appointments/inventory/check/Ibuprofen
Accept: application/json

### בדיקת זמינות - תרופה שלא קיימת
GET http://localhost:8082/api/appointments/inventory/check/NonExistent
Accept: application/json

### קבלת פרטי מלאי של תרופה
GET http://localhost:8082/api/appointments/inventory/Aspirin
Accept: application/json

### -------------------------------------------
### 8. INVENTORY MANAGEMENT
### -------------------------------------------

### עדכון כמות מלאי
PUT http://localhost:8083/api/inventory/Aspirin?quantity=150
Accept: application/json

### קבלת פריטים עם מלאי נמוך
GET http://localhost:8083/api/inventory/low-stock
Accept: application/json

### קבלת פריטים שפג תוקפם בקרוב
GET http://localhost:8083/api/inventory/expiring-soon
Accept: application/json

### קבלת כל פריטי המלאי
GET http://localhost:8083/api/inventory
Accept: application/json

### -------------------------------------------
### 9. APPOINTMENT OPERATIONS
### -------------------------------------------

### יצירת תור חדש עם תרופות
POST http://localhost:8082/api/appointments
Content-Type: application/json

{
  "appointmentMedicationsDTOs": [
    {
      "medicationId": "med-001",
      "name": "Aspirin",
      "description": "Pain reliever",
      "price": 9.99,
      "quantity": 2
    },
    {
      "medicationId": "med-002",
      "name": "Ibuprofen",
      "description": "Anti-inflammatory",
      "price": 12.50,
      "quantity": 1
    }
  ]
}

### -------------------------------------------
### 10. FULL FLOW TEST
### -------------------------------------------

### שלב 1: בדוק שכל השירותים פועלים
GET http://localhost:8082/api/appointments/health/all
Accept: application/json

### שלב 2: הוסף תרופות (סעיף 4)

### שלב 3: הוסף מלאי (סעיף 5)

### שלב 4: בדוק זמינות
GET http://localhost:8082/api/appointments/inventory/check/Aspirin
Accept: application/json

### שלב 5: צור תור
POST http://localhost:8082/api/appointments
Content-Type: application/json

{
  "appointmentMedicationsDTOs": [
    {
      "medicationId": "med-001",
      "name": "Aspirin",
      "description": "Pain reliever",
      "price": 9.99,
      "quantity": 2
    }
  ]
}

### שלב 6: בדוק Load Balancing (הרץ 10 פעמים)
GET http://localhost:8082/api/appointments/test-loadbalancer
Accept: application/json

### -------------------------------------------
### 11. EUREKA DASHBOARD
### -------------------------------------------

### פתח בדפדפן:
### http://localhost:8761

### תראה את השירותים הבאים רשומים:
### - APPOINTMENT-SERVICE (1 instance)
### - MEDICAL-SERVICE (3 instances: 8081, 8091, 8092)
### - MEDICAL-INVENTORY-SERVICE (2 instances: 8083, 8093)
```

<div dir="rtl">

-----

## 9. הוראות הרצה

### סדר הפעלת השירותים

</div>

```mermaid
graph LR
    subgraph "Step 1: Infrastructure"
        D1[ Docker MongoDB]
        D2[ Docker MySQL Appointment]
        D3[ Docker MySQL Inventory]
    end
    
    subgraph "Step 2: Discovery"
        E[ Eureka Server<br/>Port 8761]
    end
    
    subgraph "Step 3: Services"
        MS1[ Medical 8081]
        MS2[ Medical 8091]
        MS3[ Medical 8092]
        IS1[ Inventory 8083]
        IS2[ Inventory 8093]
    end
    
    subgraph "Step 4: Gateway"
        AS[ Appointment 8082]
    end
    
    D1 & D2 & D3 --> E
    E --> MS1 & MS2 & MS3 & IS1 & IS2
    MS1 & MS2 & MS3 & IS1 & IS2 --> AS
```

<div dir="rtl">

### פקודות Docker

</div>

```bash
# 1. MongoDB (עבור Medical Service)
docker run -d \
  --name mongodb_medical \
  -p 27018:27017 \
  -e MONGO_INITDB_ROOT_USERNAME=root \
  -e MONGO_INITDB_ROOT_PASSWORD=admin \
  mongo:latest

# 2. MySQL Appointment
docker run -d \
  --name mysql_appointment \
  -p 3307:3306 \
  -e MYSQL_ROOT_PASSWORD=admin \
  -e MYSQL_DATABASE=appointment_db \
  mysql:8.0

# 3. MySQL Inventory
docker run -d \
  --name mysql_inventory \
  -p 3308:3306 \
  -e MYSQL_ROOT_PASSWORD=admin \
  -e MYSQL_DATABASE=inventory_db \
  mysql:8.0
```

<div dir="rtl">

### הרצת Instances מרובים

כדי להריץ instances מרובים של אותו שירות, השתמש בפרמטר `--server.port`:

**Medical Service:**

</div>

```bash
# Instance 1 (default)
java -jar medical-service.jar

# Instance 2
java -jar medical-service.jar --server.port=8091

# Instance 3
java -jar medical-service.jar --server.port=8092
```

<div dir="rtl">

**Inventory Service:**

</div>

```bash
# Instance 1 (default)
java -jar inventory-service.jar

# Instance 2
java -jar inventory-service.jar --server.port=8093
```

<div dir="rtl">

**או ב-IntelliJ:**

1. פתח את ה-Run Configuration
2. שכפל את הקונפיגורציה
3. הוסף ב-VM Options: `-Dserver.port=8091`

-----

## 10. תרשימי זרימה

### Flow: Health Check All

</div>

```mermaid
flowchart TD
    A[Client Request<br/>GET /api/appointments/health/all] --> B[Appointment Service]
    B --> C{Check Self}
    C --> D[ Self OK]
    D --> E[Call Medical Service via Feign]
    E --> F{Eureka Lookup}
    F --> G[Get Instance List]
    G --> H[Load Balancer Selection]
    H --> I[Call Medical Instance]
    I --> J{Response?}
    J -->|Success| K[ Medical OK]
    J -->|Failure| L[ Medical DOWN]
    K --> M[Call Inventory Service via Feign]
    L --> M
    M --> N{Eureka Lookup}
    N --> O[Get Instance List]
    O --> P[Load Balancer Selection]
    P --> Q[Call Inventory Instance]
    Q --> R{Response?}
    R -->|Success| S[ Inventory OK]
    R -->|Failure| T[ Inventory DOWN]
    S --> U[Build Combined Response]
    T --> U
    U --> V[Return to Client]
```

<div dir="rtl">

### Flow: Create Appointment with Medications

</div>

```mermaid
flowchart TD
    A[Client POST<br/>/api/appointments] --> B[AppointmentController]
    B --> C[AppointmentService.placeAppointment]
    C --> D[Create Appointment Entity]
    D --> E[Set Current Date]
    E --> F{For Each Medication DTO}
    F --> G[Create AppointmentMedications]
    G --> H[Set medication details]
    H --> I[Link to Appointment]
    I --> F
    F -->|Done| J[Save to Database]
    J --> K[Return Success Message]
    K --> L[Client receives confirmation]
    
    style A fill:#123
    style L fill:#456
```

<div dir="rtl">

### Flow: Load Balancing in Action

</div>

```mermaid
sequenceDiagram
    participant C as Client
    participant AS as Appointment Service
    participant LB as Load Balancer<br/>(Round Robin)
    participant MS1 as Medical:8081
    participant MS2 as Medical:8091
    participant MS3 as Medical:8092
    
    Note over C,MS3: Request 1
    C->>AS: GET /test-loadbalancer
    AS->>LB: Get instance
    LB->>MS1: Request
    MS1-->>AS: "port: 8081"
    AS-->>C: "port: 8081"
    
    Note over C,MS3: Request 2
    C->>AS: GET /test-loadbalancer
    AS->>LB: Get instance
    LB->>MS2: Request
    MS2-->>AS: "port: 8091"
    AS-->>C: "port: 8091"
    
    Note over C,MS3: Request 3
    C->>AS: GET /test-loadbalancer
    AS->>LB: Get instance
    LB->>MS3: Request
    MS3-->>AS: "port: 8092"
    AS-->>C: "port: 8092"
    
    Note over C,MS3: Request 4 - Cycle Repeats
    C->>AS: GET /test-loadbalancer
    AS->>LB: Get instance
    LB->>MS1: Request
    MS1-->>AS: "port: 8081"
    AS-->>C: "port: 8081"
```

<div dir="rtl">

### Entity Relationship Diagram

</div>

```mermaid
erDiagram
    APPOINTMENT ||--o{ APPOINTMENT_MEDICATIONS : contains
    
    APPOINTMENT {
        Long id PK
        Date appointmentDate
    }
    
    APPOINTMENT_MEDICATIONS {
        Long id PK
        Long appointment_id FK
        String medicationId
        String name
        String description
        double price
        Integer quantity
    }
    
    MEDICATION {
        String id PK
        String name
        String description
        double price
        boolean available
    }
    
    INVENTORY_ITEM {
        Long id PK
        String medicationId
        String medicationName
        int quantity
        int minQuantity
        LocalDate expiryDate
        String location
        LocalDateTime lastUpdated
    }
```

<div dir="rtl">

-----

## סיכום

מסמך זה כולל את כל השינויים הנדרשים כדי שפרויקט ה-Microservices יעבוד בצורה מלאה:

1. **Medical Service** - נוספו endpoints חסרים: `health`, `/{id}`, `/available`
2. **Inventory Service** - נוספו endpoints חסרים: `health`, `/check/{name}`, `/byName/{name}`, `PUT /{name}`
3. **Feign Clients** - עודכנו להתאים ל-endpoints החדשים
4. **application.properties** - תוקן שם השירות של Inventory ל-`medical-inventory-service`

כל הבדיקות בקובץ `test_phase2_plus_fixed.http` צריכות לעבוד לאחר יישום התיקונים.

</div>
