<div dir="rtl">

-----

# מדריך : מערכת Microservices לשירותי בריאות - שלב ראשון

## תוכן עניינים

1. סקירה כללית ומטרות
2. ארכיטקטורת המערכת
3. הסבר רכיבי המערכת
4. שלב א': הקמת התשתית (Docker)
5. שלב ב': הקמת Eureka Server
6. שלב ג': פיתוח Medical Service
7. שלב ד': פיתוח Appointment Service
8. שלב ה': פיתוח Medical Inventory Service (הרחבה)
9. זרימת העבודה במערכת
10. בדיקות והרצה
11. פתרון תקלות ומשאבים נוספים
12. מילון מושגים

-----

## 1\. סקירה כללית

מסמך זה מתעד את השלב הראשון בבניית מערכת מיקרוסרוויסים (MicroServices) מקיפה לניהול שירותי בריאות. המערכת כוללת ארבעה שירותים עיקריים המתקשרים ביניהם ומשתמשים בטכנולוגיות מתקדמות.

**מטרות הלמידה:**

* הקמת ארכיטקטורה מבוזרת באמצעות Spring Cloud.
* עבודה עם מסדי נתונים מסוגים שונים (Polyglot Persistence).
* שימוש בקונטיינרים (Docker) לפריסת תשתית.
* פיתוח ב-IntelliJ Ultimate תוך שימוש בכלים מתקדמים.

-----

## 3\. ארכיטקטורת המערכת

```mermaid
graph TB
    subgraph "Client Layer"
        Client[לקוח/דפדפן]
    end
    
    subgraph "Service Discovery"
        Eureka[Eureka Server<br/>Port: 8761]
    end
    
    subgraph "Microservices"
        MS[Medical Service<br/>Port: 8081]
        AS[Appointment Service<br/>Port: 8082]
        MIS[Medical Inventory Service<br/>Port: 8083]
        NS[Notification Service<br/>Port: 8084]
    end
    
    subgraph "Databases"
        Mongo[(MongoDB<br/>Port: 27018)]
        MySQL1[(MySQL<br/>Port: 3307)]
        MySQL2[(MySQL<br/>Port: 3308)]
    end
    
    Client --> Eureka
    Client --> MS
    Client --> AS
    Client --> MIS
    Client --> NS
    
    MS --> Eureka
    AS --> Eureka
    MIS --> Eureka
    NS --> Eureka
    
    MS --> Mongo
    AS --> MySQL1
    MIS --> MySQL2
    
    AS -.תקשורת בין שירותים.-> MS
    AS -.שליחת אירועים.-> NS
```

-----

## 4\. הסבר רכיבי המערכת

### 1\. Eureka Server - שרת גילוי שירותים

**מהו Eureka?**
Eureka הוא שרת Service Discovery שפותח על ידי Netflix כחלק מ-Spring Cloud. תפקידו המרכזי:

- רישום דינמי של כל המיקרוסרוויסים במערכת.
- מתן אפשרות לשירותים למצוא זה את זה ללא הגדרות קשיחות.
- ניטור מצב הבריאות של השירותים.
- איזון עומסים אוטומטי.

**יתרונות שימוש ב-Eureka:**

- גמישות: אין צורך בהגדרות IP קבועות.
- עמידות: אם שירות נופל, Eureka מסיר אותו מהרשימה.
- קלות הרחבה: ניתן להוסיף instances נוספים בקלות.

### 2\. Docker - פלטפורמת קונטיינרים

**מהו Docker?**
Docker הוא פלטפורמה לפיתוח, העברה והרצה של אפליקציות בקונטיינרים. קונטיינר הוא יחידה סטנדרטית של תוכנה שאורזת את הקוד ואת כל התלויות שלו.

**יתרונות שימוש ב-Docker:**

- בידוד מלא בין השירותים והמסדי נתונים.
- התנהגות זהה בסביבות פיתוח, בדיקות וייצור.
- קלות התקנה ופריסה.
- ניהול משאבים יעיל.

**קונטיינרים במערכת שלנו:**

- MongoDB Container
- MySQL Container (מספר instances)
- אפשרות להריץ את השירותים עצמם בקונטיינרים.

### 3\. MongoDB - מסד נתונים מסוג NoSQL

**מהו MongoDB?**
MongoDB הוא מסד נתונים מסוג Document-Based NoSQL. הנתונים מאוחסנים כמסמכי JSON (BSON בפועל).

**מתי משתמשים ב-MongoDB?**

- מבני נתונים גמישים שמשתנים לעתים קרובות.
- צורך בביצועים גבוהים לקריאה וכתיבה.
- נתונים היררכיים או מקוננים.
- קנה מידה אופקי.

**שימוש במערכת שלנו:**
Medical Service משתמש ב-MongoDB לאחסון מידע על תרופות וטיפולים בגלל מבנה הנתונים הגמיש של פרטי תרופות וצורך בביצועים גבוהים לקטלוג גדול.

### 4\. MySQL - מסד נתונים יחסי

**מהו MySQL?**
MySQL הוא מסד נתונים יחסי (RDBMS) הפופולרי ביותר בעולם הקוד הפתוח. משתמש בשפת SQL לניהול נתונים.

**מתי משתמשים ב-MySQL?**

- נתונים מובנים עם קשרים מוגדרים.
- צורך ב-ACID Transactions.
- שאילתות מורכבות עם JOINs.
- שלמות נתונים קריטית.

**שימוש במערכת שלנו:**
Appointment Service משתמש ב-MySQL כי ישנם קשרים ברורים בין תורים, מטופלים ותרופות, וצורך בעסקאות (Transactions) לקביעת תורים.

### 5\. IntelliJ IDEA Ultimate - כלי הפיתוח

**מהו IntelliJ IDEA Ultimate?**
IntelliJ IDEA הוא IDE מתקדם של חברת JetBrains לפיתוח Java ו-Spring Boot.

**תוספים ויכולות שנשתמש בהן:**

* **תוסף Spring Initializr:** יצירה מהירה של פרויקטי Spring Boot, בחירת תלויות באופן ויזואלי.
* **תוסף Docker:** ניהול קונטיינרים ישירות מה-IDE, צפייה בלוגים.
* **תוסף Database Tools:** חיבור ישיר למסדי נתונים, הרצת שאילתות SQL/NoSQL, עריכת נתונים בטבלאות.
* **תוסף HTTP Client:** בדיקת REST APIs, שמירת בקשות HTTP לשימוש חוזר.
* **תוסף Lombok:** ייצור אוטומטי של Getters/Setters, Constructors.

-----

## 5\. שלב א': הקמת התשתית (Docker)

לפני כתיבת הקוד, נכין את סביבת מסדי הנתונים באמצעות פקודות Docker בטרמינל.

**1. MongoDB (עבור Medical Service):**

*שים לב: נשתמש בפורט 27018 למניעת התנגשות.*

*שים לב: להגדרות: username, password.*

</div>

```bash
docker run -d \
  --name mongodb_medical \
  -p 27018:27017 \
  -e MONGO_INITDB_ROOT_USERNAME=root \
  -e MONGO_INITDB_ROOT_PASSWORD=admin \
  mongo:latest
```

```terminaloutput
intellij terminal cmd:
docker run -d --name mongodb_medical -p 27018:27017 -e MONGO_INITDB_ROOT_USERNAME=root -e MONGO_INITDB_ROOT_PASSWORD=admin mongo:latest
```

<div dir="rtl">

**2. MySQL Appointment (עבור Appointment Service):**

*שים לב: נשתמש בפורט 3307 למניעת התנגשות.*

*שים לב: להגדרת password.*

</div>

```bash
docker run -d \
  --name mysql_appointment \
  -p 3307:3306 \
  -e MYSQL_ROOT_PASSWORD=admin \
  -e MYSQL_DATABASE=appointment_db \
  mysql:8.0
```

```terminaloutput
intellij terminal cmd:
docker run -d --name mysql_appointment -p 3307:3306 -e MYSQL_ROOT_PASSWORD=admin -e MYSQL_DATABASE=appointment_db mysql:8.0
```

<div dir="rtl">

**3. MySQL Inventory (עבור Inventory Service):**

*שים לב: נשתמש בפורט 3308 למניעת התנגשות.*

*שים לב: להגדרת password.*

</div>

```bash
docker run -d \
  --name mysql_inventory \
  -p 3308:3306 \
  -e MYSQL_ROOT_PASSWORD=admin \
  -e MYSQL_DATABASE=inventory_db \
  mysql:8.0
```

```terminaloutput
intellij terminal cmd:
docker run -d --name mysql_inventory -p 3308:3306 -e MYSQL_ROOT_PASSWORD=admin -e MYSQL_DATABASE=inventory_db mysql:8.0
```


<div dir="rtl">

-----

## 6\. שלב ב': הקמת Eureka Server

זהו לב המערכת. כל השירותים יירשמו כאן.

### תלויות Maven (קובץ pom.xml)

</div>

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-netflix-eureka-server</artifactId>
    </dependency>
</dependencies>
```

<div dir="rtl">

### מבנה תיקיות וקבצים

</div>

```
eureka-server/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/example/eurekaserver/
│       │       └── EurekaServerApplication.java
│       └── resources/
│           └── application.properties
```

<div dir="rtl">

### לא לשכוח אנוטציה @EnableEurekaServer במחלקה הראשית!

### קוד המערכת

**1. הגדרות (application.properties):**

</div>

```properties
spring.application.name=eureka-server
server.port=8761

eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false
```

<div dir="rtl">

**2. מחלקה ראשית (EurekaServerApplication.java):**

</div>

```java
package com.example.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
```

<div dir="rtl">

-----

## 7\. שלב ג': פיתוח Medical Service

שירות זה מנהל את המידע הרפואי ב-MongoDB.

### תלויות Maven

* Spring Web
* Spring Data MongoDB
* Eureka Client
* Lombok

### מבנה תיקיות וקבצים

</div>

```
medical-service/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/example/medicalservice/
│       │       ├── MedicalServiceApplication.java
│       │       ├── controller/
│       │       │   └── MedicationController.java
│       │       ├── dto/
│       │       │   ├── MedicationRequest.java
│       │       │   └── MedicationResponse.java
│       │       ├── model/
│       │       │   └── Medication.java
│       │       ├── repository/
│       │       │   └── MedicationRepository.java
│       │       └── service/
│       │           └── MedicationService.java
│       └── resources/
│           └── application.properties
```

<div dir="rtl">

### קוד המערכת

**1. הגדרות (application.properties):**

</div>

```properties
spring.application.name=medical-service
server.port=8081

spring.data.mongodb.host=localhost
spring.data.mongodb.port=27018
spring.data.mongodb.database=medical
spring.data.mongodb.username=root
spring.data.mongodb.password=admin
spring.data.mongodb.authentication-database=admin

eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
```

<div dir="rtl">

**2. המודל (Medication.java):**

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

**3. ה-DTOs:**

*MedicationRequest.java*

</div>

```java
package com.example.medicalservice.dto;
import lombok.Data;

@Data
public class MedicationRequest {
    private String name;
    private String description;
    private double price;
}
```

<div dir="rtl">

*MedicationResponse.java*

</div>

```java
package com.example.medicalservice.dto;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MedicationResponse {
    private String id;
    private String name;
    private String description;
    private double price;
}
```

<div dir="rtl">

**4. Repository (MedicationRepository.java):**

</div>

```java
package com.example.medicalservice.repository;
import com.example.medicalservice.model.Medication;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MedicationRepository extends MongoRepository<Medication, String> {
}
```

<div dir="rtl">

**5. Service (MedicationService.java):**

</div>

```java
package com.example.medicalservice.service;

import com.example.medicalservice.dto.*;
import com.example.medicalservice.model.Medication;
import com.example.medicalservice.repository.MedicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MedicationService {
    
    private final MedicationRepository medicationRepository;
    
    public void createMedication(MedicationRequest request) {
        Medication medication = Medication.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .build();
        medicationRepository.save(medication);
    }
    
    public List<MedicationResponse> getAllMedications() {
        return medicationRepository.findAll().stream()
                .map(med -> MedicationResponse.builder()
                        .id(med.getId())
                        .name(med.getName())
                        .description(med.getDescription())
                        .price(med.getPrice())
                        .build())
                .toList();
    }
}
```

<div dir="rtl">

**6. Controller (MedicationController.java):**

</div>

```java
package com.example.medicalservice.controller;

import com.example.medicalservice.dto.*;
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
    public void createMedication(@RequestBody MedicationRequest request) {
        medicationService.createMedication(request);
    }
    
    @GetMapping("/all")
    public List<MedicationResponse> getAllMedications() {
        return medicationService.getAllMedications();
    }
}
```

<div dir="rtl">

-----

## 8\. שלב ד': פיתוח Appointment Service



שירות זה מנהל תורים ב-MySQL.

### תלויות Maven

* Spring Web
* Spring Data JPA
* MySQL Driver
* Eureka Client
* Lombok

### מבנה תיקיות וקבצים

</div>


```
appointment-service/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/example/appointmentservice/
│       │       ├── AppointmentServiceApplication.java
│       │       ├── controller/
│       │       │   └── AppointmentController.java
│       │       ├── dto/
│       │       │   ├── AppointmentRequest.java
│       │       │   └── AppointmentMedicationsDTO.java
│       │       ├── entity/
│       │       │   ├── Appointment.java
│       │       │   └── AppointmentMedications.java
│       │       ├── repository/
│       │       │   └── AppointmentRepository.java
│       │       └── service/
│       │           └── AppointmentService.java
│       └── resources/
│           └── application.properties
```

<div dir="rtl">

### קוד המערכת

**1. הגדרות (application.properties):**

</div>

```properties
spring.application.name=appointment-service
server.port=8082

spring.datasource.url=jdbc:mysql://localhost:3307/appointment_db?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
```

<div dir="rtl">

**2. הישויות (Entities):**

*Appointment.java*

</div>

```java
package com.example.appointmentservice.entity;
import jakarta.persistence.*;
import lombok.*;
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
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    
    private Date appointmentDate;
    
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "appointment")
    private List<AppointmentMedications> medicationsList;
}
```

<div dir="rtl">

*AppointmentMedications.java*

</div>

```java
package com.example.appointmentservice.entity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "appointment_medications")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AppointmentMedications {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    
    @ManyToOne
    @JoinColumn(name = "appointment_id", referencedColumnName = "id")
    private Appointment appointment;
    
    private String medicationId;
    private String name;
    private String description;
    private double price;
    private Integer quantity;
}
```

<div dir="rtl">

**3. ה-DTOs:**

*AppointmentRequest.java*

</div>

```java
package com.example.appointmentservice.dto;
import lombok.Data;
import java.util.List;

@Data
public class AppointmentRequest {
    private List<AppointmentMedicationsDTO> appointmentMedicationsDTOs;
}
```

<div dir="rtl">

*AppointmentMedicationsDTO.java*

</div>

```java
package com.example.appointmentservice.dto;
import lombok.Data;

@Data
public class AppointmentMedicationsDTO {
    private String medicationId;
    private String name;
    private String description;
    private double price;
    private Integer quantity;
}
```

<div dir="rtl">

**4. Repository (AppointmentRepository.java):**

</div>

```java
package com.example.appointmentservice.repository;
import com.example.appointmentservice.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
}
```

<div dir="rtl">

**5. Service (AppointmentService.java):**

</div>

```java
package com.example.appointmentservice.service;

import com.example.appointmentservice.dto.AppointmentRequest;
import com.example.appointmentservice.entity.*;
import com.example.appointmentservice.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class AppointmentService {
    
    private final AppointmentRepository appointmentRepository;
    
    public void placeAppointment(AppointmentRequest request) {
        Appointment appointment = new Appointment();
        appointment.setMedicationsList(new ArrayList<>());
        appointment.setAppointmentDate(new Date(System.currentTimeMillis()));
        
        request.getAppointmentMedicationsDTOs().forEach(dto -> {
            AppointmentMedications item = AppointmentMedications.builder()
                    .medicationId(dto.getMedicationId())
                    .name(dto.getName())
                    .description(dto.getDescription())
                    .price(dto.getPrice())
                    .quantity(dto.getQuantity())
                    .appointment(appointment)
                    .build();
            
            appointment.getMedicationsList().add(item);
        });
        
        appointmentRepository.save(appointment);
    }
}
```

<div dir="rtl">

**6. Controller (AppointmentController.java):**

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

-----

## 9\. שלב ה': פיתוח Medical Inventory Service (שיפור)



שירות זה מנהל מלאי, בודק זמינות ומחשב סטטוסים.


### תלויות Maven

* Spring Web
* Spring Data JPA
* MySQL Driver
* Eureka Client
* Lombok

### מבנה תיקיות וקבצים

</div>

```
inventory-service/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/example/inventoryservice/
│       │       ├── InventoryServiceApplication.java
│       │       ├── controller/
│       │       │   └── InventoryController.java
│       │       ├── dto/
│       │       │   ├── InventoryItemRequest.java
│       │       │   └── InventoryItemResponse.java
│       │       ├── entity/
│       │       │   └── InventoryItem.java
│       │       ├── repository/
│       │       │   └── InventoryRepository.java
│       │       └── service/
│       │           └── InventoryService.java
│       └── resources/
│           └── application.properties
```

<div dir="rtl">

### קוד המערכת

**1. הגדרות (application.properties):**

</div>

```properties
spring.application.name=inventory-service
server.port=8083

# פורט 3308
spring.datasource.url=jdbc:mysql://localhost:3308/inventory_db?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
```

<div dir="rtl">

**2. המודל (InventoryItem.java):**

</div>

```java
package com.example.inventoryservice.entity;
import jakarta.persistence.*;
import lombok.*;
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
    
    private int quantity;
    private int minQuantity;
    private LocalDate expiryDate;
    private String location;
    private LocalDateTime lastUpdated;
    
    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}
```

<div dir="rtl">

**3. Repository (InventoryRepository.java):**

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
    
    @Query("SELECT i FROM InventoryItem i WHERE i.quantity <= i.minQuantity")
    List<InventoryItem> findLowStockItems();
    
    @Query("SELECT i FROM InventoryItem i WHERE i.expiryDate <= :date")
    List<InventoryItem> findItemsExpiringBefore(@Param("date") LocalDate date);
}
```

<div dir="rtl">

**4. ה-DTOs:**

**InventoryItemRequest.java**

</div>

```Java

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

**InventoryItemResponse.java**

</div>

```Java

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

**4. Service (InventoryService.java):**
כולל לוגיקה עסקית: בדיקת זמינות וחישוב שדות DTO.

</div>

```java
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
```

<div dir="rtl">

**5. Controller (InventoryController.java):**

</div>

```java
package com.example.inventoryservice.controller;
import com.example.inventoryservice.dto.InventoryItemRequest;
import com.example.inventoryservice.dto.InventoryItemResponse;
import com.example.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {
    
    private final InventoryService inventoryService;
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void addInventoryItem(@RequestBody InventoryItemRequest request) {
        inventoryService.addInventoryItem(request);
    }
    
    @GetMapping("/{id}")
    public InventoryItemResponse getInventoryItem(@PathVariable Long id) {
        return inventoryService.getInventoryItem(id);
    }
    
    @GetMapping("/check-availability/{medicationId}")
    public boolean checkAvailability(@PathVariable String medicationId, @RequestParam int quantity) {
        return inventoryService.isAvailable(medicationId, quantity);
    }
}
```

<div dir="rtl">

-----

## 10\. זרימת העבודה במערכת

התרשים הבא מדגים את התהליך שבו שירות התורים רושם את עצמו ב-Eureka, ולאחר מכן מתקשר עם שירותים אחרים כדי להשלים את קביעת התור.

```mermaid
sequenceDiagram
    participant Client
    participant Eureka
    participant AppointmentService
    participant MedicalService
    participant MySQL
    participant MongoDB
    
    Note over Client,MongoDB: הרשמת שירותים
    AppointmentService->>Eureka: Register Service
    MedicalService->>Eureka: Register Service
    
    Note over Client,MongoDB: קביעת תור חדש
    Client->>AppointmentService: POST /api/appointments
    AppointmentService->>Eureka: Get MedicalService Location
    Eureka-->>AppointmentService: MedicalService Details
    AppointmentService->>MedicalService: GET /api/medications/all
    MedicalService->>MongoDB: Query Medications
    MongoDB-->>MedicalService: Medications Data
    MedicalService-->>AppointmentService: Medications List
    AppointmentService->>MySQL: Save Appointment
    MySQL-->>AppointmentService: Confirmation
    AppointmentService-->>Client: Appointment Created
```

-----

## 11\. בדיקות והרצה

### שימוש ב-IntelliJ HTTP Client

ניתן ליצור קובץ עם סיומת `.http` בפרויקט ולהריץ את הבקשות ישירות מה-IDE.

**יצירת תרופה ב-Medical Service:**

</div>

```http
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "medication1",
  "description": "description 1",
  "price": 10.0
}
```

<div dir="rtl">

**קבלת כל התרופות:**

</div>

```http
GET http://localhost:8081/api/medications/all
```

<div dir="rtl">

**הוספת מלאי ב-Inventory Service:**

</div>

```http
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicationId": "1",
  "medicationName": "medication1",
  "quantity": 100,
  "minQuantity": 10,
  "expiryDate": "2025-12-31"
}
```

<div dir="rtl">

**קביעת תור ב-Appointment Service:**

</div>

```http
POST http://localhost:8082/api/appointments
Content-Type: application/json

{
  "appointmentMedicationsDTOs": [
    {
      "medicationId": "1",
      "name": "medication1",
      "description": "desc",
      "price": 10.0,
      "quantity": 2
    }
  ]
}
```

<div dir="rtl">

-----

## 12\. פתרון תקלות ומשאבים נוספים

### בעיות נפוצות

1.  **Eureka Server לא מוצא שירותים:**

    * ודא שבכל ה-`application.properties` מוגדר:
      `eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/`
    * ודא שהוספת את האנוטציה `@EnableEurekaServer` במחלקה הראשית של שרת ה-Eureka.

2.  **שגיאת חיבור ל-Database:**

    * ודא שהקונטיינר רץ (`docker ps`).
    * בדוק התאמה בין הפורט ב-Docker לפורט ב-properties.
    * בדוק שם משתמש וסיסמה (root/password או root/admin).

3.  **Port Already in Use:**

    * שנה את הפורט ב-`application.properties` או סגור את התהליך התפוס.

### המשך הפיתוח - שלבים הבאים

* **Notification Service:** שליחת הודעות למשתמשים.
* **API Gateway:** ניהול כניסה מרכזית.
* **Distributed Tracing:** מעקב אחר בקשות.
* **Circuit Breaker:** טיפול בנפילות.


-----

## 12\. מילון מושגים

**Microservices - מיקרוסרוויסים**
ארכיטקטורת תוכנה שבה אפליקציה מורכבת משירותים עצמאיים קטנים, כל אחד רץ בתהליך נפרד ומתקשר עם האחרים באמצעות APIs.

**Service Discovery - גילוי שירותים**
מנגנון המאפשר לשירותים לגלות ולתקשר עם שירותים אחרים ללא צורך בהגדרות קשיחות של כתובות IP ופורטים.

**REST API - ממשק תכנות יישומים**
ממשק המבוסס על פרוטוקול HTTP המאפשר תקשורת בין שירותים באמצעות בקשות כמו GET, POST, PUT, DELETE.

**Container - קונטיינר**
יחידת תוכנה סטנדרטית שאורזת קוד ותלויות יחד, מאפשרת הרצה עקבית בכל סביבה.

**Docker Image - תמונת דוקר**
תבנית לקריאה בלבד המכילה את כל מה שנדרש להרצת אפליקציה או שירות.

**Docker Container - קונטיינר דוקר**
מופע פעיל של Docker Image, סביבה מבודדת להרצת אפליקציה.

**NoSQL Database - מסד נתונים לא יחסי**
מסד נתונים שאינו משתמש בטבלאות יחסיות, מתאים לנתונים לא מובנים או גמישים.

**Document Database - מסד נתונים מבוסס מסמכים**
סוג של NoSQL המאחסן נתונים כמסמכי JSON, כמו MongoDB.

**RDBMS - מערכת ניהול מסדי נתונים יחסית**
מסד נתונים המשתמש בטבלאות וקשרים ביניהן, כמו MySQL.

**JPA - Java Persistence API**
ממשק סטנדרטי לניהול נתונים יחסיים באפליקציות Java.

**ORM - Object-Relational Mapping**
טכניקה להמרה בין אובייקטים בקוד לרשומות במסד נתונים יחסי.

**DTO - Data Transfer Object**
אובייקט המשמש להעברת נתונים בין שכבות או שירותים באפליקציה.

**Entity - ישות**
מחלקה המייצגת טבלה במסד נתונים במודל ORM.

**Repository - מאגר נתונים**
שכבת גישה לנתונים המספקת ממשק לביצוע פעולות CRUD.

**CRUD - Create, Read, Update, Delete**
ארבע הפעולות הבסיסיות על נתונים.

**Annotation - הערת קוד**
תגית מטא-דאטה בקוד Java שמספקת מידע לקומפיילר או ל-framework.

**Lombok - ספריית Lombok**
כלי Java שמפחית קוד boilerplate באמצעות annotations.

**Spring Boot - ספריית Spring Boot**
framework לבניית אפליקציות Java, מפשט הגדרות ותצורות.

**Spring Cloud - ספריית Spring Cloud**
אוסף כלים לבניית מערכות מבוזרות ומיקרוסרוויסים.

**Maven - כלי ניהול תלויות**
כלי לניהול תלויות ובניית פרויקטים ב-Java.

**POM - Project Object Model**
קובץ XML המגדיר את תלויות הפרויקט ב-Maven.

**Dependency - תלות**
ספרייה או module חיצוני שהפרויקט זקוק לו.

**Port - פורט**
מספר המזהה נקודת קצה לתקשורת רשת, כל שירות רץ על פורט ייחודי.

**Endpoint - נקודת קצה**
כתובת URL ספציפית באפליקציה שמטפלת בבקשות HTTP.

**JSON - JavaScript Object Notation**
פורמט טקסט קל למחשוב להעברת נתונים.

**HTTP Status Code - קוד סטטוס HTTP**
מספר המציין את תוצאת בקשת HTTP (200 = הצלחה, 404 = לא נמצא, וכו').

**Foreign Key - מפתח זר**
שדה בטבלה המפנה למפתח ראשי בטבלה אחרת, יוצר קשר בין טבלאות.

**Primary Key - מפתח ראשי**
שדה ייחודי בטבלה המזהה כל רשומה באופן חד-משמעי.

**One-to-Many - קשר אחד-לרבים**
קשר בין טבלאות שבו רשומה אחת בטבלה א' מקושרת למספר רשומות בטבלה ב'.

**Eureka Client - לקוח Eureka**
שירות הנרשם ב-Eureka Server ויכול לגלות שירותים אחרים.

**Health Check - בדיקת בריאות**
מנגנון לבדיקה אוטומטית שהשירות פועל כראוי.

**Load Balancing - איזון עומסים**
חלוקת בקשות בין מספר instances של שירות.

</div>