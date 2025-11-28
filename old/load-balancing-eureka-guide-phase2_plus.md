<div dir="rtl">

# Phase 2 plus: קבצים מעודכנים ל-Load Balancing עם Feign

---

## תוכן עניינים

- [קבצים לעדכון](#קבצים-לעדכון)
- [AppointmentController.java](#1-appointmentcontrollerjava)
- [AppointmentServiceWithFeign.java](#2-appointmentservicewithfeignjava)
- [קובץ test_phase3.http](#3-קובץ-test_phase3http)
- [איך להשתמש](#איך-להשתמש-ב-intellij)

---

## קבצים לעדכון

| קובץ | מיקום | מה נוסף |
|------|-------|---------|
| AppointmentController.java | controller/ | health, health/all, inventory/{name} |
| AppointmentServiceWithFeign.java | service/ | health checks, getInventory, updateInventory |

### קובץ חדש

| קובץ | מיקום | תוכן |
|------|-------|------|
| test_phase3.http | שורש הפרויקט | 10 סעיפי בדיקות |

---

## 1. AppointmentController.java

**מיקום:** `src/main/java/com/example/appointmentservice/controller/`

</div>

```java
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
```

<div dir="rtl">

---

## 2. AppointmentServiceWithFeign.java

**מיקום:** `src/main/java/com/example/appointmentservice/service/`

</div>

```java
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
```

<div dir="rtl">

---

## 3. קובץ test_phase3.http

**מיקום:** שורש הפרויקט או תיקיית `http/`

### מבנה קובץ הבדיקות

| סעיף | תוכן |
|------|------|
| 1 | Health Checks |
| 2 | Load Balancing Tests |
| 3 | Medical Service via Feign |
| 4 | Inventory Service via Feign |
| 5 | Appointment Operations |
| 6 | Direct Service Tests |
| 7 | Eureka Dashboard |
| 8 | Setup Data - Medical |
| 9 | Setup Data - Inventory |
| 10 | Full Flow Test |

</div>

```http
### ===========================================
### Phase 3: Load Balancing & Feign Tests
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
### 3. MEDICAL SERVICE via Feign
### -------------------------------------------

### קבלת כל התרופות
GET http://localhost:8082/api/appointments/medications
Accept: application/json

### קבלת תרופה לפי ID (החלף ב-ID אמיתי מ-MongoDB)
GET http://localhost:8082/api/appointments/medications/6745678abc123def456
Accept: application/json

### -------------------------------------------
### 4. INVENTORY SERVICE via Feign
### -------------------------------------------

### בדיקת זמינות תרופה במלאי
GET http://localhost:8082/api/appointments/inventory/check/Aspirin
Accept: application/json

### קבלת פרטי מלאי של תרופה
GET http://localhost:8082/api/appointments/inventory/Aspirin
Accept: application/json

### -------------------------------------------
### 5. APPOINTMENT OPERATIONS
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
### 6. DIRECT SERVICE TESTS (Optional)
### בדיקות ישירות לשירותים - לא דרך Appointment
### -------------------------------------------

### Medical Service ישירות - Instance 1
GET http://localhost:8081/api/medications/health
Accept: application/json

### Medical Service ישירות - Instance 2
GET http://localhost:8091/api/medications/health
Accept: application/json

### Medical Service ישירות - Instance 3
GET http://localhost:8092/api/medications/health
Accept: application/json

### Inventory Service ישירות - Instance 1
GET http://localhost:8083/api/inventory/health
Accept: application/json

### Inventory Service ישירות - Instance 2
GET http://localhost:8093/api/inventory/health
Accept: application/json

### -------------------------------------------
### 7. EUREKA DASHBOARD
### -------------------------------------------

### פתח בדפדפן:
### http://localhost:8761

### -------------------------------------------
### 8. SETUP DATA - Medical Service
### הוסף תרופות למערכת
### -------------------------------------------

### הוספת תרופה 1 - Aspirin
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Aspirin",
  "description": "Pain reliever and anti-inflammatory",
  "price": 9.99,
  "category": "Pain Relief",
  "requiresPrescription": false
}

### הוספת תרופה 2 - Ibuprofen
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Ibuprofen",
  "description": "Non-steroidal anti-inflammatory drug",
  "price": 12.50,
  "category": "Pain Relief",
  "requiresPrescription": false
}

### הוספת תרופה 3 - Amoxicillin
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Amoxicillin",
  "description": "Antibiotic for bacterial infections",
  "price": 25.00,
  "category": "Antibiotics",
  "requiresPrescription": true
}

### -------------------------------------------
### 9. SETUP DATA - Inventory Service
### הוסף מלאי למערכת
### -------------------------------------------

### הוספת מלאי - Aspirin
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicineName": "Aspirin",
  "quantity": 100
}

### הוספת מלאי - Ibuprofen
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicineName": "Ibuprofen",
  "quantity": 50
}

### הוספת מלאי - Amoxicillin
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicineName": "Amoxicillin",
  "quantity": 30
}

### עדכון כמות מלאי
PUT http://localhost:8083/api/inventory/Aspirin?quantity=150
Accept: application/json

### -------------------------------------------
### 10. FULL FLOW TEST
### -------------------------------------------

### שלב 1: בדוק שכל השירותים פועלים
GET http://localhost:8082/api/appointments/health/all

### שלב 2: הוסף תרופות (סעיף 8)

### שלב 3: הוסף מלאי (סעיף 9)

### שלב 4: בדוק זמינות
GET http://localhost:8082/api/appointments/inventory/check/Aspirin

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
```

<div dir="rtl">

---

## איך להשתמש ב-IntelliJ

1. **שים את הקובץ** `test_phase2_plus.http` בתיקיית הפרויקט
2. **פתח את הקובץ** ב-IntelliJ
3. **לחץ על החץ הירוק** ליד כל בקשה להרצה
4. **לבדיקת Load Balancing** - הרץ את אותה בקשה 5-10 פעמים

</div>
