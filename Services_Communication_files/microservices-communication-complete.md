<div dir="rtl">

# תקשורת בין שירותים במערכת Microservices

## תוכן עניינים

- [Medical Service - שירות מידע רפואי](#medical-service)
- [Inventory Service - שירות ניהול מלאי](#inventory-service)
- [Appointment Service - שירות ניהול תורים](#appointment-service)
- [הגדרות תקשורת](#הגדרות-תקשורת)
- [זרימת עבודה](#זרימת-עבודה)

---

## Medical Service

### Configuration - הגדרת RestTemplate

</div>

```java
package com.example.medicalservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AppConfig {
    
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

<div dir="rtl">

### Model - Medication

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
}
```

<div dir="rtl">

### DTOs

**MedicationRequest:**

</div>

```java
package com.example.medicalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicationRequest {
    
    private String name;
    
    private String description;
    
    private double price;
}
```

<div dir="rtl">

**MedicationResponse:**

</div>

```java
package com.example.medicalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicationResponse {
    
    private String id;
    
    private String name;
    
    private String description;
    
    private double price;
}
```

<div dir="rtl">

### Repository

</div>

```java
package com.example.medicalservice.repository;

import com.example.medicalservice.model.Medication;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MedicationRepository extends MongoRepository<Medication, String> {
}
```

<div dir="rtl">

### Service

</div>

```java
package com.example.medicalservice.service;

import com.example.medicalservice.dto.MedicationRequest;
import com.example.medicalservice.dto.MedicationResponse;
import com.example.medicalservice.model.Medication;
import com.example.medicalservice.repository.MedicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MedicationService {
    
    private final MedicationRepository medicationRepository;
    
    public MedicationResponse createMedication(MedicationRequest request) {
        Medication medication = Medication.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .build();
        
        Medication savedMedication = medicationRepository.save(medication);
        
        return mapToResponse(savedMedication);
    }
    
    public List<MedicationResponse> getAllMedications() {
        return medicationRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    public MedicationResponse getMedicationById(String id) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medication not found with id: " + id));
        
        return mapToResponse(medication);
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

### Controller

</div>

```java
package com.example.medicalservice.controller;

import com.example.medicalservice.dto.MedicationRequest;
import com.example.medicalservice.dto.MedicationResponse;
import com.example.medicalservice.service.MedicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medications")
@RequiredArgsConstructor
public class MedicationController {
    
    private final MedicationService medicationService;
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicationResponse createMedication(@RequestBody MedicationRequest request) {
        return medicationService.createMedication(request);
    }
    
    @GetMapping
    public List<MedicationResponse> getAllMedications() {
        return medicationService.getAllMedications();
    }
    
    @GetMapping("/{id}")
    public MedicationResponse getMedicationById(@PathVariable String id) {
        return medicationService.getMedicationById(id);
    }
}
```

<div dir="rtl">

### Application Properties

</div>

```properties
spring.application.name=medical-service
server.port=8081

# MongoDB Configuration
spring.data.mongodb.host=localhost
spring.data.mongodb.port=27019
spring.data.mongodb.database=medical_db
spring.data.mongodb.username=root
spring.data.mongodb.password=admin
spring.data.mongodb.authentication-database=admin

# Eureka Client Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
```

<div dir="rtl">

---

## Inventory Service

### Configuration - הגדרת RestTemplate

</div>

```java
package com.example.inventoryservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AppConfig {
    
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

<div dir="rtl">

### Entity - InventoryItem

</div>

```java
package com.example.inventoryservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_items")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InventoryItem {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "medication_id", nullable = false)
    private String medicationId;
    
    @Column(name = "medication_name", nullable = false)
    private String medicationName;
    
    @Column(nullable = false)
    private int quantity;
    
    @Column(name = "min_quantity", nullable = false)
    private int minQuantity;
    
    @Column(name = "expiry_date")
    private LocalDate expiryDate;
    
    @Column(length = 255)
    private String location;
    
    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;
    
    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}
```

<div dir="rtl">

### DTOs

**InventoryItemRequest:**

</div>

```java
package com.example.inventoryservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InventoryItemRequest {
    
    private String medicationId;
    
    private String medicationName;
    
    private int quantity;
    
    private int minQuantity;
    
    private LocalDate expiryDate;
    
    private String location;
}
```

<div dir="rtl">

**InventoryItemResponse:**

</div>

```java
package com.example.inventoryservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InventoryItemResponse {
    
    private Long id;
    
    private String medicationId;
    
    private String medicationName;
    
    private int quantity;
    
    private int minQuantity;
    
    private LocalDate expiryDate;
    
    private String location;
    
    private LocalDateTime lastUpdated;
    
    private boolean lowStock;
    
    private boolean expiringSoon;
}
```

<div dir="rtl">

**InventoryUpdateRequest:**

</div>

```java
package com.example.inventoryservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InventoryUpdateRequest {
    
    private int quantityChange;
    
    private String reason;
}
```

<div dir="rtl">

### Repository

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
    
    Optional<InventoryItem> findByMedicationId(String medicationId);
    
    List<InventoryItem> findByMedicationNameContainingIgnoreCase(String medicationName);
    
    @Query("SELECT i FROM InventoryItem i WHERE i.quantity <= i.minQuantity")
    List<InventoryItem> findLowStockItems();
    
    @Query("SELECT i FROM InventoryItem i WHERE i.expiryDate <= :date")
    List<InventoryItem> findItemsExpiringBefore(@Param("date") LocalDate date);
    
    List<InventoryItem> findByLocation(String location);
}
```

<div dir="rtl">

### Service

</div>

```java
package com.example.inventoryservice.service;

import com.example.inventoryservice.dto.InventoryItemRequest;
import com.example.inventoryservice.dto.InventoryItemResponse;
import com.example.inventoryservice.dto.InventoryUpdateRequest;
import com.example.inventoryservice.entity.InventoryItem;
import com.example.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryService {
    
    private final InventoryRepository inventoryRepository;
    
    public InventoryItemResponse addInventoryItem(InventoryItemRequest request) {
        InventoryItem item = InventoryItem.builder()
                .medicationId(request.getMedicationId())
                .medicationName(request.getMedicationName())
                .quantity(request.getQuantity())
                .minQuantity(request.getMinQuantity())
                .expiryDate(request.getExpiryDate())
                .location(request.getLocation())
                .build();
        
        InventoryItem savedItem = inventoryRepository.save(item);
        return mapToResponse(savedItem);
    }
    
    @Transactional(readOnly = true)
    public InventoryItemResponse getInventoryItem(Long id) {
        InventoryItem item = inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Inventory item not found with id: " + id));
        return mapToResponse(item);
    }
    
    @Transactional(readOnly = true)
    public InventoryItemResponse getInventoryItemByMedicationId(String medicationId) {
        InventoryItem item = inventoryRepository.findByMedicationId(medicationId)
                .orElseThrow(() -> new RuntimeException("Inventory item not found with medication id: " + medicationId));
        return mapToResponse(item);
    }
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getAllInventoryItems() {
        return inventoryRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> searchByMedicationName(String name) {
        return inventoryRepository.findByMedicationNameContainingIgnoreCase(name)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getLowStockItems() {
        return inventoryRepository.findLowStockItems()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getExpiringItems(int daysAhead) {
        LocalDate futureDate = LocalDate.now().plusDays(daysAhead);
        return inventoryRepository.findItemsExpiringBefore(futureDate)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getItemsByLocation(String location) {
        return inventoryRepository.findByLocation(location)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    public InventoryItemResponse updateQuantity(Long id, InventoryUpdateRequest request) {
        InventoryItem item = inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Inventory item not found with id: " + id));
        
        int newQuantity = item.getQuantity() + request.getQuantityChange();
        if (newQuantity < 0) {
            throw new RuntimeException("Insufficient quantity in stock");
        }
        
        item.setQuantity(newQuantity);
        InventoryItem updatedItem = inventoryRepository.save(item);
        return mapToResponse(updatedItem);
    }
    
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
    
    public InventoryItemResponse updateInventoryItem(Long id, InventoryItemRequest request) {
        InventoryItem item = inventoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Inventory item not found with id: " + id));
        
        item.setMedicationName(request.getMedicationName());
        item.setQuantity(request.getQuantity());
        item.setMinQuantity(request.getMinQuantity());
        item.setExpiryDate(request.getExpiryDate());
        item.setLocation(request.getLocation());
        
        InventoryItem updatedItem = inventoryRepository.save(item);
        return mapToResponse(updatedItem);
    }
    
    public void deleteInventoryItem(Long id) {
        if (!inventoryRepository.existsById(id)) {
            throw new RuntimeException("Inventory item not found with id: " + id);
        }
        inventoryRepository.deleteById(id);
    }
    
    @Transactional(readOnly = true)
    public boolean isAvailable(String medicationId, int requiredQuantity) {
        return inventoryRepository.findByMedicationId(medicationId)
                .map(item -> item.getQuantity() >= requiredQuantity)
                .orElse(false);
    }
    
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

### Controller

</div>

```java
package com.example.inventoryservice.controller;

import com.example.inventoryservice.dto.InventoryItemRequest;
import com.example.inventoryservice.dto.InventoryItemResponse;
import com.example.inventoryservice.dto.InventoryUpdateRequest;
import com.example.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {
    
    private final InventoryService inventoryService;
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryItemResponse addInventoryItem(@RequestBody InventoryItemRequest request) {
        return inventoryService.addInventoryItem(request);
    }
    
    @GetMapping("/{id}")
    public InventoryItemResponse getInventoryItem(@PathVariable Long id) {
        return inventoryService.getInventoryItem(id);
    }
    
    @GetMapping("/medication/{medicationId}")
    public InventoryItemResponse getByMedicationId(@PathVariable String medicationId) {
        return inventoryService.getInventoryItemByMedicationId(medicationId);
    }
    
    @GetMapping
    public List<InventoryItemResponse> getAllInventoryItems() {
        return inventoryService.getAllInventoryItems();
    }
    
    @GetMapping("/search")
    public List<InventoryItemResponse> searchByName(@RequestParam String name) {
        return inventoryService.searchByMedicationName(name);
    }
    
    @GetMapping("/low-stock")
    public List<InventoryItemResponse> getLowStockItems() {
        return inventoryService.getLowStockItems();
    }
    
    @GetMapping("/expiring")
    public List<InventoryItemResponse> getExpiringItems(@RequestParam(defaultValue = "30") int days) {
        return inventoryService.getExpiringItems(days);
    }
    
    @GetMapping("/location/{location}")
    public List<InventoryItemResponse> getItemsByLocation(@PathVariable String location) {
        return inventoryService.getItemsByLocation(location);
    }
    
    @PatchMapping("/{id}/quantity")
    public InventoryItemResponse updateQuantity(
            @PathVariable Long id,
            @RequestBody InventoryUpdateRequest request) {
        return inventoryService.updateQuantity(id, request);
    }
    
    @PutMapping("/{id}")
    public InventoryItemResponse updateInventoryItem(
            @PathVariable Long id,
            @RequestBody InventoryItemRequest request) {
        return inventoryService.updateInventoryItem(id, request);
    }
    
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInventoryItem(@PathVariable Long id) {
        inventoryService.deleteInventoryItem(id);
    }
    
    @GetMapping("/check-availability/{medicationId}")
    public boolean checkAvailability(
            @PathVariable String medicationId,
            @RequestParam int quantity) {
        return inventoryService.isAvailable(medicationId, quantity);
    }
    
    @PostMapping("/reduce-stock/{medicationId}")
    @ResponseStatus(HttpStatus.OK)
    public void reduceStock(
            @PathVariable String medicationId,
            @RequestParam int quantity) {
        inventoryService.reduceStock(medicationId, quantity);
    }
}
```

<div dir="rtl">

### Application Properties

</div>

```properties
spring.application.name=inventory-service
server.port=8083

# MySQL Configuration
spring.datasource.url=jdbc:mysql://localhost:3307/inventory_db
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# Eureka Client Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
```

<div dir="rtl">

---

## Appointment Service

### Configuration - הגדרת RestTemplate

</div>

```java
package com.example.appointmentservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AppConfig {
    
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

<div dir="rtl">

### Entities

**Appointment:**

</div>

```java
package com.example.appointmentservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Entity
@Table(name = "appointments")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Appointment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "appointment_date")
    private Date appointmentDate;
    
    @OneToMany(mappedBy = "appointment", cascade = CascadeType.ALL)
    private List<AppointmentMedications> medicationsList;
}
```

<div dir="rtl">

**AppointmentMedications:**

</div>

```java
package com.example.appointmentservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "appointment_medications")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AppointmentMedications {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "medication_id")
    private String medicationId;
    
    private String name;
    
    private int quantity;
    
    @ManyToOne
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;
}
```

<div dir="rtl">

### DTOs

**AppointmentRequest:**

</div>

```java
package com.example.appointmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AppointmentRequest {
    
    private List<AppointmentMedicationsDTO> appointmentMedicationsDTOs;
}
```

<div dir="rtl">

**AppointmentMedicationsDTO:**

</div>

```java
package com.example.appointmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AppointmentMedicationsDTO {
    
    private String medicationId;
    
    private String name;
    
    private int quantity;
}
```

<div dir="rtl">

**MedicationResponse (עבור תקשורת עם Medical Service):**

</div>

```java
package com.example.appointmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicationResponse {
    
    private String id;
    
    private String name;
    
    private String description;
    
    private double price;
}
```

<div dir="rtl">

### Repository

</div>

```java
package com.example.appointmentservice.repository;

import com.example.appointmentservice.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
}
```

<div dir="rtl">

### Service

</div>

```java
package com.example.appointmentservice.service;

import com.example.appointmentservice.dto.AppointmentMedicationsDTO;
import com.example.appointmentservice.dto.AppointmentRequest;
import com.example.appointmentservice.dto.MedicationResponse;
import com.example.appointmentservice.entity.Appointment;
import com.example.appointmentservice.entity.AppointmentMedications;
import com.example.appointmentservice.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class AppointmentService {
    
    private final AppointmentRepository appointmentRepository;
    private final RestTemplate restTemplate;

    @Transactional
    public void placeAppointment(AppointmentRequest request) {
        
        Appointment appointment = new Appointment();
        appointment.setMedicationsList(new ArrayList<>());
        appointment.setAppointmentDate(new Date());

        for (AppointmentMedicationsDTO dto : request.getAppointmentMedicationsDTOs()) {
            
            // שלב 1: בדיקה מול Medical Service - האם התרופה קיימת בכלל?
            verifyMedicationExists(dto.getMedicationId());
            
            // שלב 2: בדיקת זמינות מול Inventory Service
            checkInventoryAvailability(dto.getMedicationId(), dto.getQuantity());
            
            // שלב 3: הפחתת מלאי מול Inventory Service
            reduceInventoryStock(dto.getMedicationId(), dto.getQuantity());
            
            // שלב 4: הכנת הנתונים לשמירה
            AppointmentMedications item = AppointmentMedications.builder()
                    .medicationId(dto.getMedicationId())
                    .name(dto.getName())
                    .quantity(dto.getQuantity())
                    .appointment(appointment)
                    .build();
            
            appointment.getMedicationsList().add(item);
        }
        
        // שלב 5: שמירת התור והמרשם ב-DB
        appointmentRepository.save(appointment);
    }
    
    private void verifyMedicationExists(String medicationId) {
        String url = "http://medical-service/api/medications/" + medicationId;
        try {
            restTemplate.getForObject(url, MedicationResponse.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RuntimeException("Medication with ID " + medicationId + " does not exist in Medical Catalog");
        } catch (Exception e) {
            throw new RuntimeException("Unable to verify medication with Medical Service: " + e.getMessage());
        }
    }
    
    private void checkInventoryAvailability(String medicationId, int quantity) {
        String url = "http://inventory-service/api/inventory/check-availability/" 
                     + medicationId + "?quantity=" + quantity;
        try {
            Boolean isAvailable = restTemplate.getForObject(url, Boolean.class);
            if (isAvailable == null || !isAvailable) {
                throw new RuntimeException("Insufficient stock for medication: " + medicationId);
            }
        } catch (Exception e) {
            throw new RuntimeException("Unable to check inventory availability: " + e.getMessage());
        }
    }
    
    private void reduceInventoryStock(String medicationId, int quantity) {
        String url = "http://inventory-service/api/inventory/reduce-stock/" 
                     + medicationId + "?quantity=" + quantity;
        try {
            restTemplate.postForEntity(url, null, Void.class);
        } catch (Exception e) {
            throw new RuntimeException("Unable to reduce inventory stock: " + e.getMessage());
        }
    }
}
```

<div dir="rtl">

### Controller

</div>

```java
package com.example.appointmentservice.controller;

import com.example.appointmentservice.dto.AppointmentRequest;
import com.example.appointmentservice.service.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {
    
    private final AppointmentService appointmentService;
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public String placeAppointment(@RequestBody AppointmentRequest request) {
        appointmentService.placeAppointment(request);
        return "Appointment placed successfully";
    }
}
```

<div dir="rtl">

### Application Properties

</div>

```properties
spring.application.name=appointment-service
server.port=8082

# MySQL Configuration
spring.datasource.url=jdbc:mysql://localhost:3308/medical_db
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# Eureka Client Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
```

<div dir="rtl">

---

## הגדרות תקשורת

### תלויות Maven נדרשות

**לכל שלושת השירותים יש להוסיף:**

</div>

```xml
<dependencies>
    <!-- Spring Boot Starter Web -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    
    <!-- Eureka Client -->
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
    </dependency>
    
    <!-- Lombok -->
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
</dependencies>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2023.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

<div dir="rtl">

### Main Application Classes

**Medical Service:**

</div>

```java
package com.example.medicalservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class MedicalServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(MedicalServiceApplication.class, args);
    }
}
```

<div dir="rtl">

**Inventory Service:**

</div>

```java
package com.example.inventoryservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class InventoryServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }
}
```

<div dir="rtl">

**Appointment Service:**

</div>

```java
package com.example.appointmentservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class AppointmentServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(AppointmentServiceApplication.class, args);
    }
}
```

<div dir="rtl">

---

## זרימת עבודה

### תרשים תקשורת בין שירותים

</div>

```mermaid
sequenceDiagram
    participant Client
    participant Appointment
    participant Medical
    participant Inventory
    participant DB

    Client->>Appointment: POST /api/appointments
    
    Note over Appointment: שלב 1: בדיקה מול Medical Service
    Appointment->>Medical: GET /api/medications/{id}
    Medical->>DB: findById(id)
    DB-->>Medical: Medication
    Medical-->>Appointment: MedicationResponse
    
    Note over Appointment: שלב 2: בדיקת זמינות
    Appointment->>Inventory: GET /check-availability/{id}?quantity=X
    Inventory->>DB: findByMedicationId(id)
    DB-->>Inventory: InventoryItem
    Inventory-->>Appointment: Boolean (true/false)
    
    Note over Appointment: שלב 3: הפחתת מלאי
    Appointment->>Inventory: POST /reduce-stock/{id}?quantity=X
    Inventory->>DB: Update quantity
    Inventory-->>Appointment: Success
    
    Note over Appointment: שלב 4: שמירת תור
    Appointment->>DB: Save appointment
    Appointment-->>Client: 201 Created
```

<div dir="rtl">

### סדר הפעלת השירותים

</div>

```bash
# 1. Eureka Server
cd eureka-server
mvn spring-boot:run

# 2. Medical Service
cd medical-service
mvn spring-boot:run

# 3. Inventory Service
cd inventory-service
mvn spring-boot:run

# 4. Appointment Service
cd appointment-service
mvn spring-boot:run
```

<div dir="rtl">

### בדיקת התקשורת

**שלב 1: יצירת תרופה ב-Medical Service**

</div>

```http
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Acamol",
  "description": "Pain Relief",
  "price": 25.5
}
```

<div dir="rtl">

**שלב 2: הוספת מלאי ב-Inventory Service**

</div>

```http
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicationId": "MEDICATION_ID_FROM_STEP_1",
  "medicationName": "Acamol",
  "quantity": 1000,
  "minQuantity": 100,
  "expiryDate": "2025-12-31",
  "location": "Shelf A1"
}
```

<div dir="rtl">

**שלב 3: קביעת תור ב-Appointment Service**

</div>

```http
POST http://localhost:8082/api/appointments
Content-Type: application/json

{
  "appointmentMedicationsDTOs": [
    {
      "medicationId": "MEDICATION_ID_FROM_STEP_1",
      "name": "Acamol",
      "quantity": 2
    }
  ]
}
```

<div dir="rtl">

### נקודות מפתח בתקשורת

**1. שימוש ב-Service Names במקום IPs:**

</div>

```java
// נכון - שימוש בשם השירות
String url = "http://medical-service/api/medications/" + id;

// לא נכון - שימוש ב-IP קשיח
String url = "http://localhost:8081/api/medications/" + id;
```

<div dir="rtl">

**2. הגדרת RestTemplate עם LoadBalanced:**

</div>

```java
@Bean
@LoadBalanced  // חיוני לתקשורת דרך Eureka
public RestTemplate restTemplate() {
    return new RestTemplate();
}
```

<div dir="rtl">

**3. טיפול בשגיאות:**

</div>

```java
try {
    restTemplate.getForObject(url, ResponseClass.class);
} catch (HttpClientErrorException.NotFound e) {
    // טיפול ספציפי ב-404
} catch (Exception e) {
    // טיפול כללי בשגיאות
}
```

<div dir="rtl">

**4. שימוש ב-Transactional:**

</div>

```java
@Transactional
public void placeAppointment(AppointmentRequest request) {
    // פעולות מרובות שצריכות להתבצע יחד
}
```

<div dir="rtl">

### מבנה תיקיות מלא

</div>

```
microservices-system/
│
├── eureka-server/
│   ├── src/main/java/...
│   └── pom.xml
│
├── medical-service/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/example/medicalservice/
│   │       │       ├── config/
│   │       │       │   └── AppConfig.java
│   │       │       ├── controller/
│   │       │       │   └── MedicationController.java
│   │       │       ├── dto/
│   │       │       │   ├── MedicationRequest.java
│   │       │       │   └── MedicationResponse.java
│   │       │       ├── model/
│   │       │       │   └── Medication.java
│   │       │       ├── repository/
│   │       │       │   └── MedicationRepository.java
│   │       │       ├── service/
│   │       │       │   └── MedicationService.java
│   │       │       └── MedicalServiceApplication.java
│   │       └── resources/
│   │           └── application.properties
│   └── pom.xml
│
├── inventory-service/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/example/inventoryservice/
│   │       │       ├── config/
│   │       │       │   └── AppConfig.java
│   │       │       ├── controller/
│   │       │       │   └── InventoryController.java
│   │       │       ├── dto/
│   │       │       │   ├── InventoryItemRequest.java
│   │       │       │   ├── InventoryItemResponse.java
│   │       │       │   └── InventoryUpdateRequest.java
│   │       │       ├── entity/
│   │       │       │   └── InventoryItem.java
│   │       │       ├── repository/
│   │       │       │   └── InventoryRepository.java
│   │       │       ├── service/
│   │       │       │   └── InventoryService.java
│   │       │       └── InventoryServiceApplication.java
│   │       └── resources/
│   │           └── application.properties
│   └── pom.xml
│
└── appointment-service/
    ├── src/
    │   └── main/
    │       ├── java/
    │       │   └── com/example/appointmentservice/
    │       │       ├── config/
    │       │       │   └── AppConfig.java
    │       │       ├── controller/
    │       │       │   └── AppointmentController.java
    │       │       ├── dto/
    │       │       │   ├── AppointmentRequest.java
    │       │       │   ├── AppointmentMedicationsDTO.java
    │       │       │   └── MedicationResponse.java
    │       │       ├── entity/
    │       │       │   ├── Appointment.java
    │       │       │   └── AppointmentMedications.java
    │       │       ├── repository/
    │       │       │   └── AppointmentRepository.java
    │       │       ├── service/
    │       │       │   └── AppointmentService.java
    │       │       └── AppointmentServiceApplication.java
    │       └── resources/
    │           └── application.properties
    └── pom.xml
```

<div dir="rtl">

### סיכום נקודות חשובות

**הגדרות חובה:**

1. תלות Eureka Client בכל השירותים
2. הוספת `@EnableDiscoveryClient` ב-Main Application
3. יצירת RestTemplate Bean עם `@LoadBalanced`
4. שימוש בשמות שירותים ב-URLs

**תקשורת בין שירותים:**

1. Medical Service מספק מידע על תרופות
2. Inventory Service מנהל מלאי ומאמת זמינות
3. Appointment Service מתאם בין השירותים

**טיפול בשגיאות:**

1. בדיקת קיום תרופה במערכת
2. אימות זמינות במלאי
3. הפחתת מלאי בטרנזקציה
4. החזרת שגיאות ברורות

---

**סוף המסמך**

</div>
