<div dir="rtl">

-----

# תרשימי זרימה - שאילתות Microservices

## תוכן עניינים

1. [מפת השאילתות הכללית](#1-מפת-השאילתות-הכללית)
2. [Health Checks](#2-health-checks)
3. [Load Balancing Tests](#3-load-balancing-tests)
4. [Medical Service Operations](#4-medical-service-operations)
5. [Inventory Service Operations](#5-inventory-service-operations)
6. [Appointment Operations](#6-appointment-operations)
7. [Full Flow - End to End](#7-full-flow---end-to-end)
8. [Error Handling Flows](#8-error-handling-flows)

-----

## 1. מפת השאילתות הכללית

### סקירת כל ה-Endpoints במערכת

</div>

```mermaid
graph TB
    subgraph "Client Requests"
        C[👤 Client / HTTP File]
    end
    
    subgraph "Appointment Service :8082"
        A1["/api/appointments/health"]
        A2["/api/appointments/health/all"]
        A3["/api/appointments/test-loadbalancer"]
        A4["/api/appointments/test-inventory-lb"]
        A5["/api/appointments/medications"]
        A6["/api/appointments/medications/{id}"]
        A7["/api/appointments/inventory/check/{name}"]
        A8["/api/appointments/inventory/{name}"]
        A9["POST /api/appointments"]
    end
    
    subgraph "Medical Service :8081/8091/8092"
        M1["/api/medications/health"]
        M2["/api/medications"]
        M3["/api/medications/{id}"]
        M4["/api/medications/available"]
        M5["POST /api/medications"]
    end
    
    subgraph "Inventory Service :8083/8093"
        I1["/api/inventory/health"]
        I2["/api/inventory"]
        I3["/api/inventory/{id}"]
        I4["/api/inventory/check/{name}"]
        I5["/api/inventory/byName/{name}"]
        I6["PUT /api/inventory/{name}"]
        I7["POST /api/inventory"]
    end
    
    C --> A1 & A2 & A3 & A4 & A5 & A6 & A7 & A8 & A9
    C --> M1 & M2 & M3 & M4 & M5
    C --> I1 & I2 & I3 & I4 & I5 & I6 & I7
    
    A2 -.->|Feign| M1
    A2 -.->|Feign| I1
    A3 -.->|Feign| M1
    A4 -.->|Feign| I1
    A5 -.->|Feign| M2
    A6 -.->|Feign| M3
    A7 -.->|Feign| I4
    A8 -.->|Feign| I5
    
   
```

<div dir="rtl">

-----

## 2. Health Checks

### 2.1 בדיקת בריאות עצמית - Appointment Service

**שאילתה:** `GET http://localhost:8082/api/appointments/health`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service<br/>:8082
    
    C->>AS: GET /api/appointments/health
    Note over AS: קריאת server.port<br/>מה-application.properties
    AS-->>C: "Appointment Service running on port: 8082"
    
    Note over C,AS:  בדיקה פשוטה - אין תקשורת בין שירותים
```

<div dir="rtl">

### 2.2 בדיקת בריאות כל המערכת

**שאילתה:** `GET http://localhost:8082/api/appointments/health/all`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service<br/>:8082
    participant E as  Eureka Server<br/>:8761
    participant LB as  Load Balancer
    participant MS as  Medical Service<br/>:8081/8091/8092
    participant IS as  Inventory Service<br/>:8083/8093
    
    C->>AS: GET /api/appointments/health/all
    
    Note over AS: שלב 1: בדיקה עצמית
    AS->>AS: Check self status 
    
    Note over AS,MS: שלב 2: בדיקת Medical Service
    AS->>E: Resolve "medical-service"
    E-->>AS: Instances: [8081, 8091, 8092]
    AS->>LB: Select instance
    LB-->>AS: Selected: 8081
    AS->>MS: GET /api/medications/health
    
    alt Medical Service UP
        MS-->>AS: "Medical Service running on port: 8081"
        Note over AS: Medical: OK 
    else Medical Service DOWN
        MS--xAS: Connection refused / Timeout
        Note over AS: Medical: DOWN 
    end
    
    Note over AS,IS: שלב 3: בדיקת Inventory Service
    AS->>E: Resolve "medical-inventory-service"
    E-->>AS: Instances: [8083, 8093]
    AS->>LB: Select instance
    LB-->>AS: Selected: 8083
    AS->>IS: GET /api/inventory/health
    
    alt Inventory Service UP
        IS-->>AS: "Inventory Service running on port: 8083"
        Note over AS: Inventory: OK 
    else Inventory Service DOWN
        IS--xAS: Connection refused / Timeout
        Note over AS: Inventory: DOWN 
    end
    
    Note over AS: שלב 4: בניית תשובה מאוחדת
    AS-->>C: Combined Health Status
    
    Note over C: תשובה לדוגמה:<br/>=== System Health Check ===<br/>Appointment Service: 8082 - OK<br/>Medical Service: 8081 - OK<br/>Inventory Service: 8083 - OK
```

<div dir="rtl">

### 2.3 Flowchart - Health Check All

</div>

```mermaid
flowchart TD
    A[ Start: GET /health/all] --> B[Check Self Status]
    B --> C{Self OK?}
    C -->|Yes| D[ Add: Appointment OK]
    C -->|No| E[ Return Error]
    
    D --> F[Resolve medical-service from Eureka]
    F --> G[Load Balancer selects instance]
    G --> H[Call Medical /health]
    H --> I{Response?}
    I -->|Success| J[ Add: Medical OK + port]
    I -->|Timeout/Error| K[ Add: Medical DOWN + error]
    
    J --> L[Resolve medical-inventory-service from Eureka]
    K --> L
    L --> M[Load Balancer selects instance]
    M --> N[Call Inventory /health]
    N --> O{Response?}
    O -->|Success| P[ Add: Inventory OK + port]
    O -->|Timeout/Error| Q[ Add: Inventory DOWN + error]
    
    P --> R[Build Combined Response]
    Q --> R
    R --> S[ Return to Client]
    
    style A fill:#123
    style S fill:#123
    style E fill:#230000
    style K fill:#230000
    style Q fill:#230000
```

<div dir="rtl">

-----

## 3. Load Balancing Tests

### 3.1 בדיקת Load Balancing - Medical Service

**שאילתה:** `GET http://localhost:8082/api/appointments/test-loadbalancer`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service<br/>:8082
    participant E as  Eureka Server
    participant LB as  Load Balancer<br/>(Round Robin)
    participant MS1 as  Medical :8081
    participant MS2 as  Medical :8091
    participant MS3 as  Medical :8092
    
    Note over C,MS3:  Request 1
    C->>AS: GET /test-loadbalancer
    AS->>E: Get instances of "medical-service"
    E-->>AS: [8081, 8091, 8092]
    AS->>LB: Select next instance
    Note over LB: Counter: 0 → Instance 0
    LB-->>AS: 8081
    AS->>MS1: GET /api/medications/health
    MS1-->>AS: "port: 8081"
    AS-->>C: "Medical Service running on port: 8081"
    
    Note over C,MS3:  Request 2
    C->>AS: GET /test-loadbalancer
    AS->>LB: Select next instance
    Note over LB: Counter: 1 → Instance 1
    LB-->>AS: 8091
    AS->>MS2: GET /api/medications/health
    MS2-->>AS: "port: 8091"
    AS-->>C: "Medical Service running on port: 8091"
    
    Note over C,MS3:  Request 3
    C->>AS: GET /test-loadbalancer
    AS->>LB: Select next instance
    Note over LB: Counter: 2 → Instance 2
    LB-->>AS: 8092
    AS->>MS3: GET /api/medications/health
    MS3-->>AS: "port: 8092"
    AS-->>C: "Medical Service running on port: 8092"
    
    Note over C,MS3:  Request 4 - Cycle Restarts
    C->>AS: GET /test-loadbalancer
    AS->>LB: Select next instance
    Note over LB: Counter: 3 mod 3 = 0
    LB-->>AS: 8081
    AS->>MS1: GET /api/medications/health
    MS1-->>AS: "port: 8081"
    AS-->>C: "Medical Service running on port: 8081"
```

<div dir="rtl">

### 3.2 בדיקת Load Balancing - Inventory Service

**שאילתה:** `GET http://localhost:8082/api/appointments/test-inventory-lb`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service<br/>:8082
    participant E as  Eureka Server
    participant LB as  Load Balancer<br/>(Round Robin)
    participant IS1 as  Inventory :8083
    participant IS2 as  Inventory :8093
    
    Note over C,IS2:  Request 1
    C->>AS: GET /test-inventory-lb
    AS->>E: Get instances of "medical-inventory-service"
    E-->>AS: [8083, 8093]
    AS->>LB: Select next instance
    Note over LB: Counter: 0 → Instance 0
    LB-->>AS: 8083
    AS->>IS1: GET /api/inventory/health
    IS1-->>AS: "port: 8083"
    AS-->>C: "Inventory Service running on port: 8083"
    
    Note over C,IS2:  Request 2
    C->>AS: GET /test-inventory-lb
    AS->>LB: Select next instance
    Note over LB: Counter: 1 → Instance 1
    LB-->>AS: 8093
    AS->>IS2: GET /api/inventory/health
    IS2-->>AS: "port: 8093"
    AS-->>C: "Inventory Service running on port: 8093"
    
    Note over C,IS2:  Request 3 - Cycle Restarts
    C->>AS: GET /test-inventory-lb
    AS->>LB: Select next instance
    Note over LB: Counter: 2 mod 2 = 0
    LB-->>AS: 8083
    AS->>IS1: GET /api/inventory/health
    IS1-->>AS: "port: 8083"
    AS-->>C: "Inventory Service running on port: 8083"
```

<div dir="rtl">

### 3.3 Flowchart - Round Robin Algorithm

</div>

```mermaid
flowchart TD
    A[ Request Arrives] --> B[Get Service Name from Feign]
    B --> C[Query Eureka for Instances]
    C --> D{Instances Found?}
    D -->|No| E[ Throw ServiceNotFoundException]
    D -->|Yes| F[Get Instance List]
    F --> G[Get Current Counter Value]
    G --> H[Calculate: index = counter % instances.size]
    H --> I[Select Instance at index]
    I --> J[Increment Counter]
    J --> K[Make HTTP Request to Selected Instance]
    K --> L{Response OK?}
    L -->|Yes| M[ Return Response]
    L -->|No| N{Retry?}
    N -->|Yes| O[Mark Instance as Down]
    O --> G
    N -->|No| P[ Return Error]
    
    style A fill:#123
    style M fill:#005600
    style E fill:#450000
    style P fill:#560000
```

<div dir="rtl">

-----

## 4. Medical Service Operations

### 4.1 קבלת כל התרופות דרך Appointment Service

**שאילתה:** `GET http://localhost:8082/api/appointments/medications`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service<br/>:8082
    participant F as  Feign Client
    participant E as  Eureka
    participant LB as  Load Balancer
    participant MS as  Medical Service
    participant MDB as  MongoDB<br/>:27018
    
    C->>AS: GET /api/appointments/medications
    AS->>F: medicalServiceClient.getAllMedications()
    F->>E: Resolve "medical-service"
    E-->>F: Available instances
    F->>LB: Select instance
    LB-->>F: Selected instance (e.g., 8081)
    F->>MS: GET /api/medications
    
    Note over MS: MedicationController.getAllMedications()
    MS->>MS: medicationService.getAllMedications()
    MS->>MDB: medicationRepository.findAll()
    MDB-->>MS: List<Medication>
    
    Note over MS: Map entities to DTOs
    loop For each Medication
        MS->>MS: mapToResponse(medication)
    end
    
    MS-->>F: List<MedicationResponse>
    F-->>AS: List<MedicationResponse>
    AS-->>C: JSON Array of Medications
    
    Note over C: Response Example:<br/>[{"id": "abc123",<br/>"name": "Aspirin",<br/>"description": "Pain reliever",<br/>"price": 9.99}, ...]
```

<div dir="rtl">

### 4.2 קבלת תרופה לפי ID

**שאילתה:** `GET http://localhost:8082/api/appointments/medications/{id}`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service
    participant F as  Feign Client
    participant MS as  Medical Service
    participant MDB as  MongoDB
    
    C->>AS: GET /api/appointments/medications/abc123
    AS->>F: medicalServiceClient.getMedicationById("abc123")
    F->>MS: GET /api/medications/abc123
    
    Note over MS: MedicationController.getMedicationById()
    MS->>MS: medicationService.getMedicationById("abc123")
    MS->>MDB: medicationRepository.findById("abc123")
    
    alt Medication Found
        MDB-->>MS: Optional.of(Medication)
        MS->>MS: mapToResponse(medication)
        MS-->>F: MedicationResponse
        F-->>AS: MedicationResponse
        AS-->>C: {"id": "abc123", "name": "Aspirin", ...}
    else Medication Not Found
        MDB-->>MS: Optional.empty()
        MS-->>MS: throw RuntimeException
        MS-->>F: 500 Internal Server Error
        F-->>AS: FeignException
        AS-->>C: Error Response
    end
```

<div dir="rtl">

### 4.3 הוספת תרופה חדשה (Direct)

**שאילתה:** `POST http://localhost:8081/api/medications`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant MS as  Medical Service<br/>:8081
    participant SVC as  MedicationService
    participant MDB as  MongoDB<br/>:27018
    
    C->>MS: POST /api/medications<br/>{"name": "Aspirin",<br/>"description": "Pain reliever",<br/>"price": 9.99}
    
    Note over MS: @PostMapping<br/>@ResponseStatus(CREATED)
    MS->>MS: Parse MedicationRequest
    MS->>SVC: createMedication(request)
    
    Note over SVC: Build Entity
    SVC->>SVC: Medication.builder()<br/>.name("Aspirin")<br/>.description("...")<br/>.price(9.99)<br/>.available(true)<br/>.build()
    
    SVC->>MDB: medicationRepository.save(medication)
    Note over MDB: MongoDB generates _id
    MDB-->>SVC: Saved Medication with ID
    
    SVC->>SVC: mapToResponse(saved)
    SVC-->>MS: MedicationResponse
    MS-->>C: 201 Created<br/>{"id": "generated-id",<br/>"name": "Aspirin", ...}
```

<div dir="rtl">

### 4.4 Flowchart - Medical Service Operations

</div>

```mermaid
flowchart TD
    subgraph "Client Request"
        A1[GET /medications]
        A2[GET /medications/id]
        A3[POST /medications]
        A4[GET /medications/available]
    end
    
    subgraph "Controller Layer"
        B1[getAllMedications]
        B2[getMedicationById]
        B3[createMedication]
        B4[getAvailableMedications]
    end
    
    subgraph "Service Layer"
        C1[findAll + map]
        C2[findById + map]
        C3[build + save + map]
        C4[findByAvailableTrue + map]
    end
    
    subgraph "Repository Layer"
        D1[findAll]
        D2[findById]
        D3[save]
        D4[findByAvailableTrue]
    end
    
    subgraph "MongoDB"
        E[(medications collection)]
    end
    
    A1 --> B1 --> C1 --> D1 --> E
    A2 --> B2 --> C2 --> D2 --> E
    A3 --> B3 --> C3 --> D3 --> E
    A4 --> B4 --> C4 --> D4 --> E
    
    style A1 fill:#123
    style A2 fill:#123
    style A3 fill:#123
    style A4 fill:#123
```

<div dir="rtl">

-----

## 5. Inventory Service Operations

### 5.1 בדיקת זמינות תרופה במלאי (via Feign)

**שאילתה:** `GET http://localhost:8082/api/appointments/inventory/check/Aspirin`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service<br/>:8082
    participant F as  Feign Client
    participant E as  Eureka
    participant IS as  Inventory Service
    participant MySQL as  MySQL<br/>:3308
    
    C->>AS: GET /api/appointments/inventory/check/Aspirin
    
    Note over AS: AppointmentController
    AS->>AS: appointmentServiceWithFeign.checkInventory("Aspirin")
    
    Note over AS: AppointmentServiceWithFeign
    AS->>F: inventoryServiceClient.isInStock("Aspirin")
    
    F->>E: Resolve "medical-inventory-service"
    E-->>F: [8083, 8093]
    F->>IS: GET /api/inventory/check/Aspirin
    
    Note over IS: InventoryController.isInStock()
    IS->>IS: inventoryService.isInStock("Aspirin")
    IS->>MySQL: findByMedicationNameIgnoreCase("Aspirin")
    
    alt Found with quantity > 0
        MySQL-->>IS: Optional.of(InventoryItem{quantity: 100})
        IS->>IS: item.getQuantity() > 0 → true
        IS-->>F: true
        F-->>AS: Boolean.TRUE
        AS-->>C: true
    else Found with quantity = 0
        MySQL-->>IS: Optional.of(InventoryItem{quantity: 0})
        IS->>IS: item.getQuantity() > 0 → false
        IS-->>F: false
        F-->>AS: Boolean.FALSE
        AS-->>C: false
    else Not Found
        MySQL-->>IS: Optional.empty()
        IS->>IS: orElse(false)
        IS-->>F: false
        F-->>AS: Boolean.FALSE
        AS-->>C: false
    end
```

<div dir="rtl">

### 5.2 קבלת פרטי מלאי לפי שם

**שאילתה:** `GET http://localhost:8082/api/appointments/inventory/Aspirin`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service
    participant F as  Feign Client
    participant IS as  Inventory Service
    participant MySQL as  MySQL
    
    C->>AS: GET /api/appointments/inventory/Aspirin
    AS->>F: inventoryServiceClient.getInventory("Aspirin")
    F->>IS: GET /api/inventory/byName/Aspirin
    
    Note over IS: InventoryController.getInventoryByName()
    IS->>IS: inventoryService.getInventoryByMedicineName("Aspirin")
    IS->>MySQL: findByMedicationNameIgnoreCase("Aspirin")
    
    alt Found
        MySQL-->>IS: InventoryItem
        Note over IS: Calculate computed fields
        IS->>IS: lowStock = quantity <= minQuantity
        IS->>IS: expiringSoon = expiryDate < now + 30days
        IS->>IS: mapToResponse(item)
        IS-->>F: InventoryItemResponse
        F-->>AS: Object (JSON)
        AS-->>C: {"id": 1, "medicationName": "Aspirin",<br/>"quantity": 100, "lowStock": false, ...}
    else Not Found
        MySQL-->>IS: Optional.empty()
        IS-->>IS: throw RuntimeException
        IS-->>F: 500 Error
        F-->>AS: FeignException
        AS-->>C: Error Response
    end
```

<div dir="rtl">

### 5.3 הוספת פריט מלאי (Direct)

**שאילתה:** `POST http://localhost:8083/api/inventory`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant IS as  Inventory Service<br/>:8083
    participant SVC as  InventoryService
    participant MySQL as  MySQL<br/>:3308
    
    C->>IS: POST /api/inventory<br/>{"medicationId": "med-001",<br/>"medicationName": "Aspirin",<br/>"quantity": 100,<br/>"minQuantity": 10,<br/>"expiryDate": "2025-12-31",<br/>"location": "Shelf A1"}
    
    Note over IS: @PostMapping<br/>@ResponseStatus(CREATED)
    IS->>IS: Parse InventoryItemRequest
    IS->>SVC: addInventoryItem(request)
    
    Note over SVC: Build Entity
    SVC->>SVC: InventoryItem.builder()<br/>.medicationId("med-001")<br/>.medicationName("Aspirin")<br/>.quantity(100)<br/>.minQuantity(10)<br/>.expiryDate(...)<br/>.location("Shelf A1")<br/>.build()
    
    SVC->>MySQL: inventoryRepository.save(item)
    Note over MySQL: @PrePersist sets lastUpdated
    MySQL-->>SVC: Saved InventoryItem with ID
    
    SVC->>SVC: mapToResponse(saved)
    Note over SVC: Calculate lowStock, expiringSoon
    SVC-->>IS: InventoryItemResponse
    IS-->>C: 201 Created<br/>{"id": 1, "medicationName": "Aspirin", ...}
```

<div dir="rtl">

### 5.4 עדכון כמות מלאי

**שאילתה:** `PUT http://localhost:8083/api/inventory/Aspirin?quantity=150`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant IS as  Inventory Service
    participant SVC as  InventoryService
    participant MySQL as  MySQL
    
    C->>IS: PUT /api/inventory/Aspirin?quantity=150
    
    Note over IS: @PutMapping("/{medicineName}")
    IS->>IS: Extract: medicineName="Aspirin", quantity=150
    IS->>SVC: updateQuantityByName("Aspirin", 150)
    
    SVC->>MySQL: findByMedicationNameIgnoreCase("Aspirin")
    
    alt Found
        MySQL-->>SVC: InventoryItem{quantity: 100}
        SVC->>SVC: item.setQuantity(150)
        SVC->>MySQL: inventoryRepository.save(item)
        Note over MySQL: @PreUpdate sets lastUpdated
        MySQL-->>SVC: Updated InventoryItem
        SVC->>SVC: mapToResponse(updated)
        SVC-->>IS: InventoryItemResponse
        IS-->>C: {"id": 1, "quantity": 150, ...}
    else Not Found
        MySQL-->>SVC: Optional.empty()
        SVC-->>SVC: throw RuntimeException
        SVC-->>IS: Exception
        IS-->>C: 500 Error
    end
```

<div dir="rtl">

### 5.5 Flowchart - Inventory Operations

</div>

```mermaid
flowchart TD
    subgraph "Via Appointment Service (Feign)"
        F1["/appointments/inventory/check/{name}"]
        F2["/appointments/inventory/{name}"]
    end
    
    subgraph "Direct Access"
        D1["POST /inventory"]
        D2["GET /inventory/{id}"]
        D3["GET /inventory/byName/{name}"]
        D4["PUT /inventory/{name}?quantity=X"]
        D5["GET /inventory/low-stock"]
        D6["GET /inventory/expiring-soon"]
    end
    
    subgraph "Service Methods"
        S1[isInStock]
        S2[getInventoryByMedicineName]
        S3[addInventoryItem]
        S4[getInventoryItem]
        S5[updateQuantityByName]
        S6[getLowStockItems]
        S7[getExpiringSoonItems]
    end
    
    subgraph "Repository Queries"
        R1[findByMedicationNameIgnoreCase]
        R2[findById]
        R3[save]
        R4[findLowStockItems]
        R5[findItemsExpiringBefore]
    end
    
    F1 --> S1 --> R1
    F2 --> S2 --> R1
    D1 --> S3 --> R3
    D2 --> S4 --> R2
    D3 --> S2
    D4 --> S5 --> R1
    D4 --> R3
    D5 --> S6 --> R4
    D6 --> S7 --> R5
    
    style F1 fill:#123
    style F2 fill:#123
    style D1 fill:#234
    style D2 fill:#234
    style D3 fill:#234
    style D4 fill:#234
    style D5 fill:#234
    style D6 fill:#234
```

<div dir="rtl">

-----

## 6. Appointment Operations

### 6.1 יצירת תור חדש עם תרופות

**שאילתה:** `POST http://localhost:8082/api/appointments`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AC as  AppointmentController
    participant AS as  AppointmentService
    participant AR as  AppointmentRepository
    participant MySQL as  MySQL<br/>:3307
    
    C->>AC: POST /api/appointments<br/>{"appointmentMedicationsDTOs": [<br/>  {"medicationId": "med-001",<br/>   "name": "Aspirin", ...},<br/>  {"medicationId": "med-002",<br/>   "name": "Ibuprofen", ...}<br/>]}
    
    Note over AC: @PostMapping<br/>@ResponseStatus(CREATED)
    AC->>AC: Parse AppointmentRequest
    AC->>AS: placeAppointment(request)
    
    Note over AS: Create Parent Entity
    AS->>AS: new Appointment()
    AS->>AS: setMedicationsList(new ArrayList<>())
    AS->>AS: setAppointmentDate(new Date())
    
    Note over AS: Process Each Medication DTO
    loop For each AppointmentMedicationsDTO
        AS->>AS: AppointmentMedications.builder()<br/>.medicationId(dto.getMedicationId())<br/>.name(dto.getName())<br/>.description(dto.getDescription())<br/>.price(dto.getPrice())<br/>.quantity(dto.getQuantity())<br/>.appointment(appointment)<br/>.build()
        AS->>AS: appointment.getMedicationsList().add(item)
    end
    
    AS->>AR: appointmentRepository.save(appointment)
    Note over AR: CascadeType.ALL saves children too
    AR->>MySQL: INSERT INTO appointments
    AR->>MySQL: INSERT INTO appointment_medications (x2)
    MySQL-->>AR: Saved with generated IDs
    
    AR-->>AS: Saved Appointment
    AS-->>AC: void (success)
    AC-->>C: 201 Created<br/>"Appointment placed successfully!"
```

<div dir="rtl">

### 6.2 Entity Relationship - Appointment

</div>

```mermaid
erDiagram
    APPOINTMENT ||--o{ APPOINTMENT_MEDICATIONS : contains
    
    APPOINTMENT {
        Long id PK "AUTO_INCREMENT"
        Date appointmentDate "תאריך התור"
    }
    
    APPOINTMENT_MEDICATIONS {
        Long id PK "AUTO_INCREMENT"
        Long appointment_id FK "מפתח זר"
        String medicationId "ID של התרופה"
        String name "שם התרופה"
        String description "תיאור"
        double price "מחיר"
        Integer quantity "כמות"
    }
```

<div dir="rtl">

### 6.3 Flowchart - Create Appointment

</div>

```mermaid
flowchart TD
    A[ POST /api/appointments] --> B[Parse JSON Body]
    B --> C[Extract appointmentMedicationsDTOs]
    C --> D[Create new Appointment]
    D --> E[Set appointmentDate = now]
    E --> F[Initialize empty medications list]
    
    F --> G{More DTOs?}
    G -->|Yes| H[Get next DTO]
    H --> I[Build AppointmentMedications]
    I --> J[Set all fields from DTO]
    J --> K[Set parent reference: appointment]
    K --> L[Add to appointment's list]
    L --> G
    
    G -->|No| M[Save Appointment to DB]
    M --> N[JPA Cascade saves children]
    N --> O[Generate IDs]
    O --> P[ Return success message]
    
    style A fill:#123
    style P fill:#005600
```

<div dir="rtl">

-----

## 7. Full Flow - End to End

### 7.1 תרחיש מלא: הוספת תרופה, מלאי, ויצירת תור

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant MS as  Medical Service
    participant IS as  Inventory Service
    participant AS as  Appointment Service
    participant MDB as  MongoDB
    participant MySQL1 as  MySQL Inventory
    participant MySQL2 as  MySQL Appointment
    
    Note over C,MySQL2:  Step 1: Add Medication
    C->>MS: POST /api/medications<br/>{"name": "NewMed", "price": 15.99}
    MS->>MDB: Save medication
    MDB-->>MS: Generated ID: "abc123"
    MS-->>C:  201 Created {"id": "abc123", ...}
    
    Note over C,MySQL2:  Step 2: Add Inventory
    C->>IS: POST /api/inventory<br/>{"medicationId": "med-new",<br/>"medicationName": "NewMed",<br/>"quantity": 50}
    IS->>MySQL1: Save inventory item
    MySQL1-->>IS: Generated ID: 5
    IS-->>C:  201 Created {"id": 5, ...}
    
    Note over C,MySQL2:  Step 3: Check Availability
    C->>AS: GET /inventory/check/NewMed
    AS->>IS: Feign: GET /api/inventory/check/NewMed
    IS->>MySQL1: findByMedicationNameIgnoreCase
    MySQL1-->>IS: InventoryItem{quantity: 50}
    IS-->>AS: true
    AS-->>C:  true (in stock)
    
    Note over C,MySQL2:  Step 4: Create Appointment
    C->>AS: POST /api/appointments<br/>{"appointmentMedicationsDTOs": [<br/>{"medicationId": "med-new",<br/>"name": "NewMed",<br/>"quantity": 2}]}
    AS->>MySQL2: Save appointment + medications
    MySQL2-->>AS: Saved
    AS-->>C:  201 "Appointment placed successfully!"
    
    Note over C,MySQL2:  Step 5: Verify (Optional)
    C->>AS: GET /health/all
    AS->>MS: Health check
    MS-->>AS: OK
    AS->>IS: Health check
    IS-->>AS: OK
    AS-->>C:  All services healthy
```

<div dir="rtl">

### 7.2 Flowchart - Complete User Journey

</div>

```mermaid
flowchart TD
    subgraph "Phase 1: Setup Data"
        A1[ Start] --> A2[Add Medications to Medical Service]
        A2 --> A3[Add Inventory Items to Inventory Service]
    end
    
    subgraph "Phase 2: Verification"
        A3 --> B1[Check System Health]
        B1 --> B2{All Services UP?}
        B2 -->|No| B3[ Fix Issues]
        B3 --> B1
        B2 -->|Yes| B4[Check Medication Exists]
        B4 --> B5[Check Inventory Available]
    end
    
    subgraph "Phase 3: Business Operation"
        B5 --> C1{Stock Available?}
        C1 -->|No| C2[ Cannot Create Appointment]
        C1 -->|Yes| C3[Create Appointment with Medications]
        C3 --> C4[ Appointment Created]
    end
    
    subgraph "Phase 4: Validation"
        C4 --> D1[Test Load Balancing]
        D1 --> D2[Verify Round Robin Works]
        D2 --> D3[🎉 Flow Complete]
    end
    
    style A1 fill:#003400
    style D3 fill:#008900
    style C2 fill:#670000
```

<div dir="rtl">

-----

## 8. Error Handling Flows

### 8.1 תרופה לא נמצאה

**שאילתה:** `GET http://localhost:8082/api/appointments/medications/nonexistent-id`

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service
    participant F as  Feign Client
    participant MS as  Medical Service
    participant MDB as  MongoDB
    
    C->>AS: GET /api/appointments/medications/nonexistent-id
    AS->>F: medicalServiceClient.getMedicationById("nonexistent-id")
    F->>MS: GET /api/medications/nonexistent-id
    MS->>MDB: findById("nonexistent-id")
    MDB-->>MS: Optional.empty()
    
    Note over MS: RuntimeException thrown
    MS-->>MS: throw new RuntimeException<br/>("Medication not found: nonexistent-id")
    MS-->>F: 500 Internal Server Error<br/>{"error": "Medication not found..."}
    
    Note over F: FeignException created
    F-->>AS: FeignException (500)
    
    Note over AS: Exception propagates
    AS-->>C: 500 Internal Server Error<br/>{"timestamp": "...",<br/>"status": 500,<br/>"error": "Internal Server Error"}
```

<div dir="rtl">

### 8.2 שירות לא זמין

</div>

```mermaid
sequenceDiagram
    participant C as  Client
    participant AS as  Appointment Service
    participant F as  Feign Client
    participant E as  Eureka
    participant MS as  Medical Service<br/>(DOWN)
    
    C->>AS: GET /api/appointments/medications
    AS->>F: medicalServiceClient.getAllMedications()
    F->>E: Resolve "medical-service"
    
    alt No Instances Available
        E-->>F: Empty list []
        F-->>AS: FeignException<br/>(Load balancer does not contain<br/>an instance for the service)
        AS-->>C: 503 Service Unavailable
    else Instance Down
        E-->>F: [8081]
        F->>MS: GET /api/medications
        MS--xF: Connection refused
        F-->>AS: FeignException<br/>(Connection refused)
        AS-->>C: 500 Internal Server Error
    end
```

<div dir="rtl">

### 8.3 Flowchart - Error Handling

</div>

```mermaid
flowchart TD
    A[ Request Arrives] --> B[Controller receives request]
    B --> C[Call Service Layer]
    C --> D{External Service Call?}
    
    D -->|No - Local| E[Execute Local Logic]
    E --> F{Success?}
    F -->|Yes| G[ Return 200 OK]
    F -->|No| H[Throw Exception]
    
    D -->|Yes - Feign| I[Feign Client Call]
    I --> J[Eureka Lookup]
    J --> K{Instances Found?}
    K -->|No| L[ 503 Service Unavailable]
    K -->|Yes| M[Load Balancer Selection]
    M --> N[HTTP Call to Instance]
    N --> O{Response?}
    O -->|Success| P[Parse Response]
    P --> G
    O -->|Timeout| Q[ 504 Gateway Timeout]
    O -->|Connection Error| R[ 503 Service Unavailable]
    O -->|4xx/5xx| S[ Propagate Error]
    
    H --> T{Exception Type}
    T -->|Not Found| U[ 404 Not Found]
    T -->|Validation| V[ 400 Bad Request]
    T -->|Other| W[ 500 Internal Error]
    
    style G fill:#123
    style L fill:#560000
    style Q fill:#560000
    style R fill:#560000
    style S fill:#560000
    style U fill:#123
    style V fill:#123
    style W fill:#560000
```

<div dir="rtl">

-----

## סיכום - מפת זרימות

</div>

```mermaid
mindmap
  root((Microservices<br/>Flows))
    Health Checks
      Self Health
      All Services Health
      Service Discovery
    Load Balancing
      Round Robin
      Instance Selection
      Failover
    Medical Operations
      Create Medication
      Get All
      Get By ID
      Get Available
    Inventory Operations
      Add Item
      Check Stock
      Update Quantity
      Low Stock Alert
    Appointment Operations
      Create Appointment
      Add Medications
      Cascade Save
    Error Handling
      Not Found
      Service Down
      Timeout
```

<div dir="rtl">

-----

## טבלת סיכום - כל השאילתות

| # | שאילתה | שירותים מעורבים | סוג זרימה |
|---|--------|-----------------|-----------|
| 1 | GET /appointments/health | AS | עצמית |
| 2 | GET /appointments/health/all | AS → MS, IS | Feign + LB |
| 3 | GET /appointments/test-loadbalancer | AS → MS | Feign + LB |
| 4 | GET /appointments/test-inventory-lb | AS → IS | Feign + LB |
| 5 | GET /appointments/medications | AS → MS | Feign + LB |
| 6 | GET /appointments/medications/{id} | AS → MS | Feign + LB |
| 7 | GET /appointments/inventory/check/{name} | AS → IS | Feign + LB |
| 8 | GET /appointments/inventory/{name} | AS → IS | Feign + LB |
| 9 | POST /appointments | AS → MySQL | עצמית |
| 10 | POST /medications | MS → MongoDB | עצמית (Direct) |
| 11 | POST /inventory | IS → MySQL | עצמית (Direct) |
| 12 | PUT /inventory/{name} | IS → MySQL | עצמית (Direct) |

**מקרא:**
- **AS** = Appointment Service
- **MS** = Medical Service  
- **IS** = Inventory Service
- **LB** = Load Balancer

</div>
