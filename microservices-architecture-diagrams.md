<div dir="rtl">

# תרשימי ארכיטקטורה - מערכת Microservices רפואית

## תוכן עניינים

1. [תרשים ארכיטקטורה כללי](#1-תרשים-ארכיטקטורה-כללי)
2. [תרשים רכיבים מפורט](#2-תרשים-רכיבים-מפורט)
3. [זרימת בקשה - Feign + LoadBalancer + Eureka](#3-זרימת-בקשה)
4. [תרשים Eureka High Availability](#4-תרשים-eureka-high-availability)
5. [תרשים Load Balancing](#5-תרשים-load-balancing)
6. [תרשים בסיסי נתונים](#6-תרשים-בסיסי-נתונים)
7. [תרשים Failover](#7-תרשים-failover)
8. [תרשים Sequence - Full Flow](#8-תרשים-sequence---full-flow)

-----

## 1. תרשים ארכיטקטורה כללי

</div>

```mermaid
graph TB
    subgraph "Client Layer"
        CLIENT[Client Application<br/>HTTP Requests]
    end

    subgraph "API Gateway Layer"
        AS[Appointment Service<br/>Port: 8082<br/>Gateway + Feign Clients]
    end

    subgraph "Service Discovery Layer - HA Cluster"
        E1[Eureka Server 1<br/>Port: 8761<br/>Primary]
        E2[Eureka Server 2<br/>Port: 8762<br/>Backup]
        E1 <-->|Replication| E2
    end

    subgraph "Business Services Layer"
        subgraph "Medical Service Cluster"
            MS1[Medical Service<br/>Port: 8081]
            MS2[Medical Service<br/>Port: 8091]
            MS3[Medical Service<br/>Port: 8092]
        end
        
        subgraph "Inventory Service Cluster"
            IS1[Inventory Service<br/>Port: 8083]
            IS2[Inventory Service<br/>Port: 8093]
        end
    end

    subgraph "Data Layer"
        MONGO[(MongoDB<br/>Port: 27018<br/>medical_db)]
        MYSQL1[(MySQL<br/>Port: 3307<br/>appointment_db)]
        MYSQL2[(MySQL<br/>Port: 3308<br/>inventory_db)]
    end

    CLIENT --> AS
    AS --> E1 & E2
    AS -.->|Feign + LoadBalancer| MS1 & MS2 & MS3
    AS -.->|Feign + LoadBalancer| IS1 & IS2
    
    MS1 & MS2 & MS3 --> E1 & E2
    IS1 & IS2 --> E1 & E2
    
    MS1 & MS2 & MS3 --> MONGO
    IS1 & IS2 --> MYSQL2
    AS --> MYSQL1
```

-----

<div dir="rtl">

## 2. תרשים רכיבים מפורט

</div>

```mermaid
graph LR
    subgraph "Eureka Cluster"
        direction TB
        E1[("Eureka 1<br/>:8761")]
        E2[("Eureka 2<br/>:8762")]
        E1 <--> E2
    end

    subgraph "Appointment Service :8082"
        direction TB
        AC[AppointmentController]
        ASWF[AppointmentServiceWithFeign]
        MSC[MedicalServiceClient<br/>@FeignClient]
        ISC[InventoryServiceClient<br/>@FeignClient]
        LB1[LoadBalancer]
        LB2[LoadBalancer]
        
        AC --> ASWF
        ASWF --> MSC
        ASWF --> ISC
        MSC --> LB1
        ISC --> LB2
    end

    subgraph "Medical Service"
        direction TB
        MC[MedicationController]
        MSV[MedicationService]
        MR[MedicationRepository]
        
        MC --> MSV --> MR
    end

    subgraph "Inventory Service"
        direction TB
        IC[InventoryController]
        ISV[InventoryService]
        IR[InventoryRepository]
        
        IC --> ISV --> IR
    end

    LB1 -->|Round Robin| MC
    LB2 -->|Round Robin| IC
    
    LB1 -.->|Get Instances| E1
    LB2 -.->|Get Instances| E1

    MR --> MONGO[(MongoDB)]
    IR --> MYSQL2[(MySQL)]
    AC --> MYSQL1[(MySQL)]
```

-----

<div dir="rtl">

## 3. זרימת בקשה

</div>

```mermaid
sequenceDiagram
    participant C as Client
    participant AS as Appointment Service<br/>:8082
    participant FC as Feign Client
    participant LB as LoadBalancer
    participant EC as Eureka Client<br/>(Local Cache)
    participant ES as Eureka Server<br/>:8761/:8762
    participant MS as Medical Service<br/>:8081/8091/8092

    Note over C,MS: שלב 1: אתחול - רישום ב-Eureka
    MS->>ES: Register: medical-service
    ES-->>EC: Sync registry to local cache

    Note over C,MS: שלב 2: בקשת Client
    C->>AS: GET /api/appointments/medications/123
    AS->>FC: medicalServiceClient.getMedicationById("123")
    
    Note over C,MS: שלב 3: Service Discovery
    FC->>LB: Need instance of "medical-service"
    LB->>EC: Get available instances
    EC-->>LB: [8081, 8091, 8092]
    
    Note over C,MS: שלב 4: Load Balancing
    LB->>LB: Round Robin Selection
    LB-->>FC: Selected: localhost:8091
    
    Note over C,MS: שלב 5: HTTP Call
    FC->>MS: GET http://localhost:8091/api/medications/123
    MS-->>FC: JSON Response
    
    Note over C,MS: שלב 6: Response
    FC-->>AS: MedicationResponse object
    AS-->>C: JSON Response
```

-----

<div dir="rtl">

## 4. תרשים Eureka High Availability

</div>

```mermaid
graph TB
    subgraph "Eureka HA Cluster"
        E1[Eureka Server 1<br/>localhost:8761<br/>eureka-server-1]
        E2[Eureka Server 2<br/>localhost:8762<br/>eureka-server-2]
        
        E1 <-->|"Peer Replication<br/>Sync Registry"| E2
    end

    subgraph "Registered Services"
        MS1[medical-service:8081]
        MS2[medical-service:8091]
        MS3[medical-service:8092]
        IS1[medical-inventory-service:8083]
        IS2[medical-inventory-service:8093]
        AS[appointment-service:8082]
    end

    MS1 & MS2 & MS3 -->|Register + Heartbeat| E1
    MS1 & MS2 & MS3 -->|Register + Heartbeat| E2
    IS1 & IS2 -->|Register + Heartbeat| E1
    IS1 & IS2 -->|Register + Heartbeat| E2
    AS -->|Register + Heartbeat| E1
    AS -->|Register + Heartbeat| E2

    subgraph "Registry Content"
        REG["
        EUREKA-SERVER: [8761, 8762]
        MEDICAL-SERVICE: [8081, 8091, 8092]
        MEDICAL-INVENTORY-SERVICE: [8083, 8093]
        APPOINTMENT-SERVICE: [8082]
        "]
    end

    E1 & E2 -.-> REG
```

-----

<div dir="rtl">

## 5. תרשים Load Balancing

</div>

```mermaid
graph TB
    subgraph "Round Robin Algorithm"
        REQ1[Request 1] --> LB
        REQ2[Request 2] --> LB
        REQ3[Request 3] --> LB
        REQ4[Request 4] --> LB
        REQ5[Request 5] --> LB
        REQ6[Request 6] --> LB
        
        LB[LoadBalancer<br/>Counter: 0,1,2,3,4,5...]
        
        LB -->|"counter % 3 = 0"| I1[Instance :8081]
        LB -->|"counter % 3 = 1"| I2[Instance :8091]
        LB -->|"counter % 3 = 2"| I3[Instance :8092]
    end

    subgraph "Distribution Result"
        R1["Request 1 → :8081"]
        R2["Request 2 → :8091"]
        R3["Request 3 → :8092"]
        R4["Request 4 → :8081"]
        R5["Request 5 → :8091"]
        R6["Request 6 → :8092"]
    end
```

```mermaid
flowchart LR
    subgraph "Load Balancer Flow"
        A[Feign Request] --> B{Get Instances<br/>from Eureka}
        B --> C[Instance List:<br/>8081, 8091, 8092]
        C --> D{Apply Algorithm}
        D -->|Round Robin| E[Select Next<br/>in Sequence]
        D -->|Random| F[Select Random<br/>Instance]
        E --> G[Route Request]
        F --> G
        G --> H[Target Instance]
    end
```

-----

<div dir="rtl">

## 6. תרשים בסיסי נתונים

</div>

```mermaid
erDiagram
    MEDICATION {
        string id PK "MongoDB ObjectId"
        string name
        string description
        double price
        boolean available
        datetime createdAt
        datetime updatedAt
    }

    INVENTORY_ITEM {
        long id PK "MySQL Auto-increment"
        string medicationId FK
        string medicationName
        int quantity
        int minQuantity
        date expiryDate
        string location
        datetime lastUpdated
    }

    APPOINTMENT {
        long id PK "MySQL Auto-increment"
        date appointmentDate
        datetime createdAt
    }

    APPOINTMENT_MEDICATIONS {
        long id PK
        long appointmentId FK
        string medicationId
        string medicationName
        int quantity
    }

    APPOINTMENT ||--o{ APPOINTMENT_MEDICATIONS : contains
    MEDICATION ||--o| INVENTORY_ITEM : "tracked in"
```

```mermaid
graph TB
    subgraph "Database Architecture"
        subgraph "MongoDB - Port 27018"
            MONGO[(medical_db)]
            MCOL[medications collection]
            MONGO --> MCOL
        end

        subgraph "MySQL - Port 3307"
            MYSQL1[(appointment_db)]
            AT[appointments table]
            AMT[appointment_medications table]
            MYSQL1 --> AT
            MYSQL1 --> AMT
            AT -->|FK| AMT
        end

        subgraph "MySQL - Port 3308"
            MYSQL2[(inventory_db)]
            IT[inventory_items table]
            MYSQL2 --> IT
        end
    end

    MS[Medical Service] --> MONGO
    IS[Inventory Service] --> MYSQL2
    AS[Appointment Service] --> MYSQL1
```

-----

<div dir="rtl">

## 7. תרשים Failover

</div>

```mermaid
graph TB
    subgraph "Normal State"
        N_E1[Eureka 1 ✓]
        N_E2[Eureka 2 ✓]
        N_E1 <--> N_E2
        N_S[Services] --> N_E1 & N_E2
    end

    subgraph "Eureka 1 Down"
        F_E1[Eureka 1 ✗]
        F_E2[Eureka 2 ✓]
        F_S[Services] --> F_E2
        F_S -.->|Failed| F_E1
    end

    subgraph "Eureka 1 Recovery"
        R_E1[Eureka 1 ✓]
        R_E2[Eureka 2 ✓]
        R_E2 -->|Sync Registry| R_E1
        R_S[Services] --> R_E1 & R_E2
    end

    Normal --> |"Eureka 1<br/>Crashes"| F_E1
    F_E2 --> |"Eureka 1<br/>Restarts"| R_E1
```

```mermaid
sequenceDiagram
    participant S as Services
    participant E1 as Eureka 1 :8761
    participant E2 as Eureka 2 :8762

    Note over S,E2: Normal Operation
    S->>E1: Heartbeat
    S->>E2: Heartbeat
    E1->>E2: Sync

    Note over S,E2: Eureka 1 Fails
    S->>E1: Heartbeat
    E1--xS: Connection Refused
    S->>E2: Heartbeat (continues working)
    
    Note over S,E2: Failover Complete
    S->>E2: All requests go to Eureka 2
    
    Note over S,E2: Eureka 1 Recovers
    E1->>E2: Request full registry
    E2-->>E1: Send registry data
    E1->>E1: Registry restored
    
    Note over S,E2: Back to Normal
    S->>E1: Heartbeat
    S->>E2: Heartbeat
```

-----

<div dir="rtl">

## 8. תרשים Sequence - Full Flow

</div>

```mermaid
sequenceDiagram
    participant C as Client
    participant AS as Appointment<br/>Service :8082
    participant E as Eureka<br/>:8761/:8762
    participant LB as Load<br/>Balancer
    participant MS as Medical<br/>Service
    participant IS as Inventory<br/>Service
    participant MDB as MongoDB
    participant MySQL as MySQL

    Note over C,MySQL: Create Appointment with Medications

    C->>AS: POST /api/appointments
    Note right of C: {date, medications: [{id, name, qty}]}

    AS->>AS: Create Appointment entity
    AS->>MySQL: Save appointment

    loop For each medication
        AS->>LB: Get medication details
        LB->>E: Resolve "medical-service"
        E-->>LB: [8081, 8091, 8092]
        LB->>MS: GET /api/medications/{id}
        MS->>MDB: findById
        MDB-->>MS: Medication
        MS-->>AS: MedicationResponse

        AS->>LB: Check inventory
        LB->>E: Resolve "medical-inventory-service"
        E-->>LB: [8083, 8093]
        LB->>IS: GET /api/inventory/check/{name}
        IS->>MySQL: findByMedicationName
        MySQL-->>IS: InventoryItem
        IS-->>AS: true/false
    end

    AS->>MySQL: Save appointment_medications
    AS-->>C: Appointment created successfully
```

-----

<div dir="rtl">

## 9. תרשים פורטים ושירותים

</div>

```mermaid
graph TB
    subgraph "Port Map"
        subgraph "Discovery Layer"
            P8761["8761<br/>Eureka Server 1"]
            P8762["8762<br/>Eureka Server 2"]
        end

        subgraph "Gateway Layer"
            P8082["8082<br/>Appointment Service"]
        end

        subgraph "Medical Service Cluster"
            P8081["8081<br/>Medical Instance 1"]
            P8091["8091<br/>Medical Instance 2"]
            P8092["8092<br/>Medical Instance 3"]
        end

        subgraph "Inventory Service Cluster"
            P8083["8083<br/>Inventory Instance 1"]
            P8093["8093<br/>Inventory Instance 2"]
        end

        subgraph "Databases"
            P27018["27018<br/>MongoDB"]
            P3307["3307<br/>MySQL Appointment"]
            P3308["3308<br/>MySQL Inventory"]
        end
    end
```

-----

<div dir="rtl">

## 10. תרשים כללי - Overview

</div>

```mermaid
graph TB
    subgraph CLIENTS["Clients"]
        WEB[Web App]
        MOB[Mobile App]
        API[API Consumer]
    end

    subgraph GATEWAY["API Gateway - Appointment Service"]
        GW[":8082<br/>Feign Clients<br/>Load Balancer"]
    end

    subgraph DISCOVERY["Service Discovery - Eureka HA"]
        EUR1[":8761"]
        EUR2[":8762"]
        EUR1 <-.-> EUR2
    end

    subgraph MEDICAL["Medical Service"]
        MED1[":8081"]
        MED2[":8091"]
        MED3[":8092"]
    end

    subgraph INVENTORY["Inventory Service"]
        INV1[":8083"]
        INV2[":8093"]
    end

    subgraph DATA["Data Stores"]
        MONG[("MongoDB<br/>:27018")]
        SQL1[("MySQL<br/>:3307")]
        SQL2[("MySQL<br/>:3308")]
    end

    CLIENTS --> GW
    GW <--> EUR1 & EUR2
    GW --> MEDICAL
    GW --> INVENTORY
    MEDICAL --> EUR1 & EUR2
    INVENTORY --> EUR1 & EUR2
    MEDICAL --> MONG
    INVENTORY --> SQL2
    GW --> SQL1

    style EUR1 fill:#123
    style EUR2 fill:#123
    style GW fill:#000045
    style MONG fill:#000045
    style SQL1 fill:#000045
    style SQL2 fill:#000045
```

-----

<div dir="rtl">

## סיכום טבלת פורטים

</div>

```
+------------------------------------------------------------------+
|                         Port Summary                              |
+------------------------------------------------------------------+
| Service                    | Port(s)          | Database          |
+------------------------------------------------------------------+
| Eureka Server 1            | 8761             | -                 |
| Eureka Server 2            | 8762             | -                 |
+------------------------------------------------------------------+
| Appointment Service        | 8082             | MySQL :3307       |
+------------------------------------------------------------------+
| Medical Service            | 8081, 8091, 8092 | MongoDB :27018    |
+------------------------------------------------------------------+
| Inventory Service          | 8083, 8093       | MySQL :3308       |
+------------------------------------------------------------------+
| MongoDB                    | 27018            | medical_db        |
| MySQL (Appointment)        | 3307             | appointment_db    |
| MySQL (Inventory)          | 3308             | inventory_db      |
+------------------------------------------------------------------+
```

