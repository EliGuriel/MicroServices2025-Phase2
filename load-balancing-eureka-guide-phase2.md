<div dir="rtl">

# Load Balancing ו-Redundancy עם Eureka

## תוכן עניינים

- [מבוא](#מבוא)
- [מושגי יסוד](#מושגי-יסוד)
  - [Load Balancing - איזון עומסים](#load-balancing---איזון-עומסים)
  - [Redundancy - יתירות](#redundancy---יתירות)
  - [High Availability - זמינות גבוהה](#high-availability---זמינות-גבוהה)
- [מה זה Feign ולמה צריך אותו](#מה-זה-feign-ולמה-צריך-אותו)
  - [הבעיה שFeign פותר](#הבעיה-שfeign-פותר)
  - [היתרונות של Feign](#היתרונות-של-feign)
  - [השוואה בין RestTemplate, WebClient ו-Feign](#השוואה-בין-resttemplate-webclient-ו-feign)
- [תאימות גרסאות](#תאימות-גרסאות)
- [ארכיטקטורה עם Load Balancing](#ארכיטקטורה-עם-load-balancing)
- [הגדרת מספר Instances ב-IntelliJ](#הגדרת-מספר-instances-ב-intellij)
  - [שיטה 1: Run Configurations](#שיטה-1-run-configurations)
  - [שיטה 2: Spring Profiles](#שיטה-2-spring-profiles)
  - [שיטה 3: Command Line](#שיטה-3-command-line)
- [שינויים בקוד לתמיכה ב-Load Balancing](#שינויים-בקוד-לתמיכה-ב-load-balancing)
  - [שלוש אופציות לתקשורת - בחר אחת!](#שלוש-אופציות-לתקשורת-בין-שירותים---בחר-אחת-בלבד)
  - [אופציה 1: RestTemplate (לא מומלץ)](#אופציה-1-resttemplate-לא-מומלץ-לפרויקטים-חדשים)
  - [אופציה 2: WebClient (Reactive)](#אופציה-2-webclient-לפרויקטים-reactive)
  - [אופציה 3: OpenFeign - מומלץ!](#אופציה-3-openfeign-client---מומלץ)
- [אלגוריתמי Load Balancing](#אלגוריתמי-load-balancing)
- [בדיקת Load Balancing](#בדיקת-load-balancing)
- [Eureka High Availability](#eureka-high-availability)
- [בעיות נפוצות ופתרונות](#בעיות-נפוצות-ופתרונות)
- [סיכום](#סיכום)

---

## מבוא

מסמך זה מסביר כיצד להגדיר Load Balancing ו-Redundancy במערכת Microservices באמצעות Eureka ו-Spring Cloud LoadBalancer. נלמד כיצד להריץ מספר instances של אותו שירות ולחלק את העומס ביניהם.

---

## מושגי יסוד

### Load Balancing - איזון עומסים

Load Balancing הוא תהליך של חלוקת בקשות נכנסות בין מספר שרתים או instances של שירות. המטרות העיקריות:

**יתרונות:**

- חלוקת עומס - אף שרת לא עמוס מדי
- שיפור ביצועים - זמני תגובה קצרים יותר
- זמינות גבוהה - אם instance אחד נופל, אחרים ממשיכים לעבוד
- Scalability - קל להוסיף instances נוספים

**סוגי Load Balancing:**

1. **Server-Side Load Balancing** - Load Balancer חיצוני (NGINX, HAProxy)
2. **Client-Side Load Balancing** - הלקוח מחליט לאיזה instance לפנות (Spring Cloud LoadBalancer)

במערכת Microservices עם Eureka אנחנו משתמשים ב-**Client-Side Load Balancing**.

### Redundancy - יתירות

Redundancy היא הוספת רכיבים כפולים למערכת כדי להבטיח המשכיות פעולה במקרה של תקלה.

**סוגי Redundancy:**

1. **Active-Active** - כל ה-instances פעילים ומטפלים בבקשות
2. **Active-Passive** - instance אחד פעיל, השאר בהמתנה לכשל

במערכת שלנו נשתמש ב-**Active-Active** - כל ה-instances מקבלים בקשות.

### High Availability - זמינות גבוהה

שילוב של Load Balancing ו-Redundancy יוצר מערכת עם זמינות גבוהה:

- אם instance אחד נופל, הבקשות עוברות אוטומטית לאחרים
- אין Single Point of Failure
- המערכת ממשיכה לעבוד גם בזמן תחזוקה

---

## מה זה Feign ולמה צריך אותו

### הגדרה

**OpenFeign** (לשעבר Netflix Feign) הוא Declarative REST Client - לקוח REST שמוגדר באמצעות הצהרות (interfaces) במקום קוד אימפרטיבי.

במילים פשוטות: במקום לכתוב קוד שבונה URLs ושולח בקשות HTTP, אתה מגדיר interface עם annotations והכל עובד אוטומטית.

### הבעיה שFeign פותר

**בלי Feign (עם RestTemplate) - הרבה קוד חוזר:**

</div>

```java
@Service
public class AppointmentService {
    
    private final RestTemplate restTemplate;
    
    public MedicationResponse getMedication(String id) {
        // צריך לכתוב URL ידנית
        String url = "http://medical-service/api/medications/" + id;
        
        // צריך לטפל בהמרות
        MedicationResponse response = restTemplate.getForObject(
            url, 
            MedicationResponse.class
        );
        
        return response;
    }
    
    public List<MedicationResponse> getAllMedications() {
        // עוד URL
        String url = "http://medical-service/api/medications";
        
        // צריך להתעסק עם Arrays
        MedicationResponse[] medications = restTemplate.getForObject(
            url, 
            MedicationResponse[].class
        );
        
        return Arrays.asList(medications);
    }
    
    public void updateMedication(String id, MedicationRequest request) {
        String url = "http://medical-service/api/medications/" + id;
        
        // צריך ליצור HttpEntity
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<MedicationRequest> entity = new HttpEntity<>(request, headers);
        
        restTemplate.exchange(url, HttpMethod.PUT, entity, Void.class);
    }
}
```

<div dir="rtl">

**עם Feign - קוד נקי ופשוט:**

</div>

```java
// שלב 1: הגדרת Interface פשוט (פעם אחת)
@FeignClient(name = "medical-service")
public interface MedicalServiceClient {
    
    @GetMapping("/api/medications/{id}")
    MedicationResponse getMedicationById(@PathVariable("id") String id);
    
    @GetMapping("/api/medications")
    List<MedicationResponse> getAllMedications();
    
    @PutMapping("/api/medications/{id}")
    void updateMedication(@PathVariable("id") String id, @RequestBody MedicationRequest request);

    @GetMapping("/api/medications/health")
    String healthCheck();
}

// שלב 2: שימוש פשוט בService
@Service
@RequiredArgsConstructor
public class AppointmentServiceWithFeign {
    
    private final MedicalServiceClient medicalServiceClient;
    
    public MedicationResponse getMedication(String id) {
        return medicalServiceClient.getMedicationById(id);  // שורה אחת!
    }
    
    public List<MedicationResponse> getAllMedications() {
        return medicalServiceClient.getAllMedications();  // שורה אחת!
    }
}
```

<div dir="rtl">

### היתרונות של Feign

| יתרון | הסבר |
|-------|------|
| **Declarative** | מגדירים מה רוצים, לא איך לעשות |
| **Type Safe** | הקומפיילר בודק טעויות בזמן קומפילציה |
| **פחות Boilerplate** | אין צורך בקוד חוזר |
| **קריאות** | קל להבין מה ה-API עושה |
| **Load Balancing מובנה** | עובד אוטומטית עם Eureka |
| **תחזוקה קלה** | שינוי במקום אחד משפיע על כל השימושים |

### איך Feign עובד מאחורי הקלעים

```mermaid
sequenceDiagram
    participant S as Service
    participant F as Feign Proxy
    participant LB as LoadBalancer
    participant E as Eureka
    participant MS as Medical Service
    
    S->>F: medicalServiceClient.getMedicationById("123")
    F->>E: Get instances of "medical-service"
    E-->>F: [8081, 8091, 8092]
    F->>LB: Select instance (Round Robin)
    LB-->>F: 8091
    F->>MS: GET http://192.168.1.100:8091/api/medications/123
    MS-->>F: JSON Response
    F-->>S: MedicationResponse object
```

**מה קורה כשקוראים למתודה:**

1. אתה קורא למתודה `getMedicationById("123")`
2. Feign יוצר Proxy שמיירט את הקריאה
3. Feign שואל את Eureka: "איפה medical-service?"
4. Eureka מחזיר רשימת instances זמינים
5. LoadBalancer בוחר instance (Round Robin)
6. Feign שולח HTTP Request
7. Feign ממיר את התשובה מ-JSON ל-Java Object
8. אתה מקבל MedicationResponse מוכן לשימוש

### השוואה בין RestTemplate, WebClient ו-Feign

| קריטריון | RestTemplate | WebClient | Feign |
|----------|--------------|-----------|-------|
| **סוג** | Synchronous | Reactive (Async) | Declarative |
| **כמות קוד** | הרבה Boilerplate | בינוני | מינימלי |
| **Load Balancing** | עם @LoadBalanced | עם @LoadBalanced | אוטומטי |
| **קריאות** | בינונית | מורכבת | גבוהה מאוד |
| **ביצועים** | טוב | מעולה (Non-blocking) | טוב |
| **עקומת למידה** | קלה | תלולה | קלה מאוד |
| **Spring Boot 3** | Deprecated | מומלץ | מומלץ |

### דוגמה - אותה פעולה בשלוש דרכים

**RestTemplate:**

</div>

```java
public MedicationResponse getMedication(String id) {
    String url = "http://medical-service/api/medications/" + id;
    return restTemplate.getForObject(url, MedicationResponse.class);
}
```

<div dir="rtl">

**WebClient:**

</div>

```java
public Mono<MedicationResponse> getMedication(String id) {
    return webClientBuilder.build()
            .get()
            .uri("http://medical-service/api/medications/{id}", id)
            .retrieve()
            .bodyToMono(MedicationResponse.class);
}
```

<div dir="rtl">

**Feign:**

</div>

```java
// Interface (הגדרה חד-פעמית)
@FeignClient(name = "medical-service")
public interface MedicalServiceClient {
    @GetMapping("/api/medications/{id}")
    MedicationResponse getMedicationById(@PathVariable("id") String id);
}

// שימוש
public MedicationResponse getMedication(String id) {
    return medicalServiceClient.getMedicationById(id);
}
```

<div dir="rtl">

### מתי להשתמש בכל אחד

**RestTemplate** - לתאימות עם קוד ישן (שים לב: מסומן כ-Deprecated)

**WebClient** - כשצריך ביצועים גבוהים, תכנות Reactive, או קריאות מקביליות

**Feign** - ברוב המקרים! קוד נקי, קריא, וקל לתחזוקה

**המלצה לפרויקט:** השתמש ב-Feign כברירת מחדל. זה הבחירה הנכונה לרוב מערכות Microservices.

---

## תאימות גרסאות

### טבלת תאימות Spring Boot / Spring Cloud

| Spring Boot | Spring Cloud | Load Balancer |
|-------------|--------------|---------------|
| 3.0.x | 2022.0.x (Kilburn) | Spring Cloud LoadBalancer |
| 3.1.x | 2022.0.x (Kilburn) | Spring Cloud LoadBalancer |
| 3.2.x | 2023.0.x (Leyton) | Spring Cloud LoadBalancer |
| 3.3.x | 2023.0.x (Leyton) | Spring Cloud LoadBalancer |
| 3.4.x | 2024.0.x | Spring Cloud LoadBalancer |
| 3.5.x | 2024.0.x | Spring Cloud LoadBalancer |

### חשוב - Netflix Ribbon הוסר!

Netflix Ribbon הוסר לחלוטין מ-Spring Cloud החל מגרסה 2020.0.0 (Ilford).

**אין להשתמש ב:**

- spring-cloud-starter-netflix-ribbon
- spring.cloud.loadbalancer.ribbon.enabled
- כל הגדרה שמכילה "ribbon"

**יש להשתמש ב:**

- spring-cloud-starter-loadbalancer
- Spring Cloud LoadBalancer (כלול אוטומטית ב-Eureka Client)

---

## ארכיטקטורה עם Load Balancing

```mermaid
graph TB
    subgraph "Client Layer"
        Client[Client Application]
    end
    
    subgraph "Service Discovery"
        Eureka[Eureka Server<br/>Port: 8761]
    end
    
    subgraph "Medical Service Instances"
        MS1[Medical Service<br/>Instance 1<br/>Port: 8081]
        MS2[Medical Service<br/>Instance 2<br/>Port: 8091]
        MS3[Medical Service<br/>Instance 3<br/>Port: 8092]
    end
    
    subgraph "Appointment Service"
        AS[Appointment Service<br/>Port: 8082<br/>+ LoadBalancer]
    end
    
    subgraph "Inventory Service Instances"
        INV1[Inventory Service<br/>Instance 1<br/>Port: 8083]
        INV2[Inventory Service<br/>Instance 2<br/>Port: 8093]
    end
    
    MS1 -->|Register| Eureka
    MS2 -->|Register| Eureka
    MS3 -->|Register| Eureka
    AS -->|Register| Eureka
    INV1 -->|Register| Eureka
    INV2 -->|Register| Eureka
    
    AS -->|Get instances| Eureka
    AS -.Round Robin.-> MS1
    AS -.Round Robin.-> MS2
    AS -.Round Robin.-> MS3
    
    AS -.Load Balance.-> INV1
    AS -.Load Balance.-> INV2
    
    Client --> AS
```

**הסבר התרשים:**

1. **Eureka Server** - כל ה-instances נרשמים אליו
2. **Medical Service** - 3 instances על פורטים שונים
3. **Inventory Service** - 2 instances על פורטים שונים
4. **Appointment Service** - משתמש ב-LoadBalancer לחלק בקשות

---

## הגדרת מספר Instances ב-IntelliJ

### שיטה 1: Run Configurations

זו השיטה הנוחה ביותר ב-IntelliJ Ultimate.

**שלב 1: פתיחת Run Configurations**

1. לחץ על התפריט Run -> Edit Configurations
2. או לחץ על החץ ליד כפתור Run ובחר Edit Configurations

**שלב 2: יצירת Configuration ראשון**

1. לחץ על + (Add New Configuration)
2. בחר Spring Boot
3. הגדר:
   - Name: MedicalService-8081
   - Main class: com.example.medicalservice.MedicalServiceApplication
   - Active profiles: (ריק)
   - Program arguments: (ריק)
   - VM options: -Dserver.port=8081

**שלב 3: שכפול Configuration**

1. בחר את Configuration שיצרת
2. לחץ על Copy Configuration (סמל של שני מסמכים)
3. שנה את:
   - Name: MedicalService-8091
   - VM options: -Dserver.port=8091

**שלב 4: יצירת Configuration שלישי**

1. שכפל שוב
2. שנה את:
   - Name: MedicalService-8092
   - VM options: -Dserver.port=8092

**שלב 5: הרצת כל ה-Instances**

ב-IntelliJ Ultimate יש אפשרות להריץ מספר configurations במקביל:

1. לחץ על Run -> Run
2. בחר MedicalService-8081 והרץ
3. חזור על הפעולה עבור 8091 ו-8092

**או השתמש ב-Compound Configuration:**

1. ב-Edit Configurations לחץ על +
2. בחר Compound
3. הוסף את כל ה-configurations של Medical Service
4. עכשיו תוכל להריץ את כולם בלחיצה אחת

### שיטה 2: Spring Profiles

**יצירת קבצי properties נפרדים:**

**application-instance1.properties:**

</div>

```properties
server.port=8081
spring.application.name=medical-service
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

**application-instance2.properties:**

```properties
server.port=8091
spring.application.name=medical-service
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

**application-instance3.properties:**

```properties
server.port=8092
spring.application.name=medical-service
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

<div dir="rtl">

**הגדרת Run Configurations עם Profiles:**

1. צור Run Configuration חדש
2. בשדה Active profiles הזן: instance1
3. שכפל ושנה ל-instance2, instance3

### שיטה 3: Command Line

**הרצה מהטרמינל:**

</div>

```bash
# Terminal 1 - Instance 1
cd medical-service
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081

# Terminal 2 - Instance 2
cd medical-service
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8091

# Terminal 3 - Instance 3
cd medical-service
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8092
```

<div dir="rtl">

**הרצה עם JAR:**

</div>

```bash
# בניית JAR
mvn clean package -DskipTests

# הרצת instances
java -jar target/medical-service-0.0.1-SNAPSHOT.jar --server.port=8081 &
java -jar target/medical-service-0.0.1-SNAPSHOT.jar --server.port=8091 &
java -jar target/medical-service-0.0.1-SNAPSHOT.jar --server.port=8092 &
```

<div dir="rtl">

---

## שינויים בקוד לתמיכה ב-Load Balancing

### הגדרת Eureka Instance ID ייחודי

**עדכון application.properties בכל שירות:**

</div>

```properties
# Server Configuration
spring.application.name=medical-service
server.port=8081

# Eureka Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true

# Instance ID ייחודי - חשוב מאוד!
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

<div dir="rtl">

**application.properties מלא של Appointment Service:**

</div>

```properties
# Server Configuration
spring.application.name=appointment-service
server.port=8082

# MySQL Configuration
spring.datasource.url=jdbc:mysql://localhost:3307/appointment_db?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# Eureka Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true

# Instance ID ייחודי - חשוב מאוד!
eureka.instance.instance-id=${spring.application.name}:${server.port}

# Spring Cloud LoadBalancer
spring.cloud.loadbalancer.enabled=true
spring.cloud.loadbalancer.cache.enabled=true
spring.cloud.loadbalancer.cache.ttl=30s
spring.cloud.loadbalancer.health-check.initial-delay=0
```

<div dir="rtl">

### RestTemplate עם LoadBalanced

---

## שלוש אופציות לתקשורת בין שירותים - בחר אחת בלבד!

**חשוב מאוד:** להלן מוצגות **3 אופציות** לתקשורת בין שירותים. **עליך לבחור רק אחת מהן!**

| אופציה | שם | סטטוס | המלצה |
|--------|-----|-------|-------|
| **אופציה 1** | RestTemplate | ישן (Deprecated) | לא מומלץ לפרויקטים חדשים |
| **אופציה 2** | WebClient | חדש, Reactive | לפרויקטים שדורשים Async |
| **אופציה 3** | **Feign** | **מומלץ!** | **הבחירה הטובה ביותר לרוב המקרים** |

**מה לבחור?**

- **פרויקט חדש?** -> השתמש ב-**Feign** (אופציה 3)
- **צריך תכנות Reactive?** -> השתמש ב-**WebClient** (אופציה 2)
- **תחזוקת קוד ישן?** -> השתמש ב-**RestTemplate** (אופציה 1)

---

### אופציה 1: RestTemplate (לא מומלץ לפרויקטים חדשים)

**שלב 1: יצירת Configuration Class**

**RestTemplateConfig.java:**

</div>

```java
package com.example.appointmentservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {
    
    @Bean
    @LoadBalanced  // חשוב מאוד! מאפשר Load Balancing
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

<div dir="rtl">

**חשוב:** יש להגדיר את ה-RestTemplate Bean **במקום אחד בלבד** - או ב-Configuration Class או ב-Application Class, אבל לא בשניהם! אחרת תקבל שגיאת:

</div>

```
BeanDefinitionOverrideException: Invalid bean definition with name 'restTemplate'
```

<div dir="rtl">

**שלב 2: שימוש ב-RestTemplate עם שם השירות**

**AppointmentService.java:**

</div>

```java
package com.example.appointmentservice.service;

import com.example.appointmentservice.dto.MedicationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentService {
    
    private final RestTemplate restTemplate;
    
    // שימוש בשם השירות במקום IP:PORT
    // Spring Cloud LoadBalancer יבחר instance אוטומטית
    private static final String MEDICAL_SERVICE_URL = "http://medical-service/api/medications";
    private static final String INVENTORY_SERVICE_URL = "http://medical-inventory-service/api/inventory";
    
    public MedicationResponse getMedication(String medicationId) {
        log.info("Fetching medication: {} from medical-service", medicationId);
        
        // LoadBalancer יבחר אוטומטית instance זמין
        MedicationResponse response = restTemplate.getForObject(
                MEDICAL_SERVICE_URL + "/" + medicationId,
                MedicationResponse.class
        );
        
        log.info("Received medication from medical-service: {}", response);
        return response;
    }
    
    public boolean checkInventory(String medicineName) {
        log.info("Checking inventory for: {} in inventory-service", medicineName);
        
        Boolean isInStock = restTemplate.getForObject(
                INVENTORY_SERVICE_URL + "/check/" + medicineName,
                Boolean.class
        );
        
        log.info("Inventory check result: {}", isInStock);
        return Boolean.TRUE.equals(isInStock);
    }
}
```

<div dir="rtl">

---

**סוף אופציה 1 - אם בחרת ב-RestTemplate, דלג על אופציות 2 ו-3!**

---

### אופציה 2: WebClient (לפרויקטים Reactive)

**שלב 1: הוספת תלויות ל-pom.xml**

</div>

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>
```

<div dir="rtl">

**שלב 2: יצירת WebClient Configuration**

**WebClientConfig.java:**

</div>

```java
package com.example.appointmentservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {
    
    @Bean
    @LoadBalanced
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}
```

<div dir="rtl">

**שלב 3: שימוש ב-WebClient**

**AppointmentServiceWithWebClient.java:**

</div>

```java
package com.example.appointmentservice.service;

import com.example.appointmentservice.dto.MedicationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentServiceWithWebClient {
    
    private final WebClient.Builder webClientBuilder;
    
    public Mono<MedicationResponse> getMedication(String medicationId) {
        log.info("Fetching medication: {} using WebClient", medicationId);
        
        return webClientBuilder.build()
                .get()
                .uri("http://medical-service/api/medications/{id}", medicationId)
                .retrieve()
                .bodyToMono(MedicationResponse.class)
                .doOnNext(response -> log.info("Received: {}", response))
                .doOnError(error -> log.error("Error: {}", error.getMessage()));
    }
    
    public Mono<Boolean> checkInventory(String medicineName) {
        log.info("Checking inventory for: {} using WebClient", medicineName);
        
        return webClientBuilder.build()
                .get()
                .uri("http://medical-inventory-service/api/inventory/check/{name}", medicineName)
                .retrieve()
                .bodyToMono(Boolean.class);
    }
}
```

<div dir="rtl">

---

**סוף אופציה 2 - אם בחרת ב-WebClient, דלג על אופציה 3!**

---

### אופציה 3: OpenFeign Client - מומלץ!

**זוהי האופציה המומלצת לרוב הפרויקטים!**

**יתרונות:**
- קוד נקי ופשוט
- Load Balancing אוטומטי
- קל לתחזוקה
- Type Safe

**שלב 1: הוספת תלויות**

</div>

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>
```

<div dir="rtl">

**שלב 2: הפעלת Feign ב-Application Class**

**AppointmentServiceApplication.java:**

</div>

```java
package com.example.appointmentservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class AppointmentServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(AppointmentServiceApplication.class, args);
    }
}
```

<div dir="rtl">

**חשוב:** אין להוסיף @LoadBalancerClient או RestTemplate Bean ב-Application Class אם כבר יש RestTemplateConfig!

**שלב 3: יצירת DTOs נכונים**

**MedicationResponse.java:**

</div>

```java
package com.example.appointmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor   // חשוב! נדרש ל-JSON deserialization
@AllArgsConstructor  // חשוב! נדרש ל-Builder
public class MedicationResponse {
    private String id;
    private String name;
    private String description;
    private double price;
}
```

<div dir="rtl">

**חשוב:** בלי @NoArgsConstructor ו-@AllArgsConstructor, Jackson לא יוכל להמיר JSON לאובייקט ותקבל שגיאה!

**AppointmentRequest.java:**

</div>

```java
package com.example.appointmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentRequest {
    private List<AppointmentMedicationsDTO> appointmentMedicationsDTOs;
}
```

<div dir="rtl">

**AppointmentMedicationsDTO.java:**

</div>

```java
package com.example.appointmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentMedicationsDTO {
    private String medicationId;
    private String name;
    private String description;
    private double price;
    private Integer quantity;
}
```

<div dir="rtl">

**שלב 4: יצירת Feign Client Interfaces**

**MedicalServiceClient.java:**

</div>

```java
package com.example.appointmentservice.client;

import com.example.appointmentservice.dto.MedicationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

// שם השירות כמו שהוא רשום ב-Eureka
@FeignClient(name = "medical-service")
public interface MedicalServiceClient {
    
    @GetMapping("/api/medications/{id}")
    MedicationResponse getMedicationById(@PathVariable("id") String id);
    
    @GetMapping("/api/medications")
    List<MedicationResponse> getAllMedications();
    
    @GetMapping("/api/medications/available")
    List<MedicationResponse> getAvailableMedications();
}
```

**InventoryServiceClient.java:**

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
    
    @GetMapping("/api/inventory/{medicineName}")
    Object getInventory(@PathVariable("medicineName") String medicineName);
    
    @PutMapping("/api/inventory/{medicineName}")
    void updateInventory(
            @PathVariable("medicineName") String medicineName,
            @RequestParam("quantity") Integer quantity
    );
}
```

<div dir="rtl">

**שלב 4: שימוש ב-Feign Clients**

**AppointmentServiceWithFeign.java:**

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
    
    public MedicationResponse getMedication(String medicationId) {
        log.info("Fetching medication: {} using Feign", medicationId);
        
        // Feign + LoadBalancer יבחר instance אוטומטית
        MedicationResponse response = medicalServiceClient.getMedicationById(medicationId);
        
        log.info("Received medication: {}", response);
        return response;
    }
    
    public boolean checkAndReserve(String medicineName, int quantity) {
        log.info("Checking and reserving: {} x{}", medicineName, quantity);
        
        // בדיקת זמינות
        Boolean isInStock = inventoryServiceClient.isInStock(medicineName);
        
        if (Boolean.TRUE.equals(isInStock)) {
            log.info("Medicine {} is in stock", medicineName);
            return true;
        }
        
        log.warn("Medicine {} is NOT in stock", medicineName);
        return false;
    }
    
    public List<MedicationResponse> getAllMedications() {
        return medicalServiceClient.getAllMedications();
    }
}
```

<div dir="rtl">

---

**סוף אופציה 3 - זו האופציה המומלצת!**

---

## סיכום האופציות

| אופציה | קבצים שצריך ליצור | המלצה |
|--------|-------------------|-------|
| **1. RestTemplate** | RestTemplateConfig.java + Service עם RestTemplate | לא מומלץ |
| **2. WebClient** | WebClientConfig.java + Service עם WebClient | לפרויקטים Reactive |
| **3. Feign** | Feign Client Interfaces + Service עם Feign | **מומלץ!** |

**אם בחרת ב-Feign (מומלץ), אתה צריך:**
1. תיקיית `client/` עם ה-Interfaces
2. `@EnableFeignClients` ב-Application Class
3. Service שמשתמש ב-Feign Clients

**אתה לא צריך:**
- ~~RestTemplateConfig.java~~
- ~~WebClientConfig.java~~

---

## אלגוריתמי Load Balancing

Spring Cloud LoadBalancer תומך במספר אלגוריתמים:

### 1. Round Robin (ברירת מחדל) - מומלץ!

מחלק בקשות בצורה שווה בין כל ה-instances לפי סדר.

</div>

```
Request 1 -> Instance 8081
Request 2 -> Instance 8091
Request 3 -> Instance 8092
Request 4 -> Instance 8081
Request 5 -> Instance 8091
...
```

<div dir="rtl">

**Round Robin עובד אוטומטית ללא שום הגדרה נוספת!** אין צורך ב-Configuration מיוחד.



**ואז הוסף ל-Application class:**

</div>

```java
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@LoadBalancerClient(name = "medical-service", configuration = CustomLoadBalancerConfig.class)
public class AppointmentServiceApplication {
    // ...
}
```

<div dir="rtl">

**חשוב:** ה-API של RandomLoadBalancer השתנה ב-Spring Cloud 4.x. הקוד הישן עם `ServiceInstanceListSupplier` ישירות לא עובד יותר!

### הגדרות LoadBalancer ב-application.properties

</div>

```properties
# Spring Cloud LoadBalancer (Spring Boot 3.x)
spring.cloud.loadbalancer.enabled=true
spring.cloud.loadbalancer.cache.enabled=true
spring.cloud.loadbalancer.cache.ttl=30s
spring.cloud.loadbalancer.health-check.initial-delay=0

# Instance ID ייחודי - חשוב מאוד לזיהוי instances ב-Eureka!
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

<div dir="rtl">

---

## בדיקת Load Balancing

### בדיקה 1: צפייה ב-Eureka Dashboard

1. פתח http://localhost:8761
2. תחת Instances currently registered תראה:
   - MEDICAL-SERVICE עם 3 instances
   - MEDICAL-INVENTORY-SERVICE עם 2 instances

### בדיקה 2: הוספת endpoint לבדיקת Load Balancing

**MedicationController.java (ב-Medical Service):**

</div>

```java
package com.example.medicalservice.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/medications")
@Slf4j
public class MedicationController {
    
    @Value("${server.port}")
    private String serverPort;
    
    @GetMapping("/health")
    public String health() {
        log.info("Health check on port: {}", serverPort);
        return "Medical Service running on port: " + serverPort;
    }
    
    // שאר המתודות...
}
```

<div dir="rtl">

**חשוב:** ודא שיש רק מתודה אחת עם `@GetMapping("/{id}")` - לא שתי מתודות עם אותו mapping!

**AppointmentController.java (ב-Appointment Service):**

</div>

```java
package com.example.appointmentservice.controller;

import com.example.appointmentservice.client.MedicalServiceClient;
import com.example.appointmentservice.client.InventoryServiceClient;
import com.example.appointmentservice.dto.MedicationResponse;
import com.example.appointmentservice.service.AppointmentServiceWithFeign;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
@Slf4j
public class AppointmentController {

    // Feign Clients - לא RestTemplate!
    private final MedicalServiceClient medicalServiceClient;
    private final InventoryServiceClient inventoryServiceClient;
    private final AppointmentServiceWithFeign appointmentService;

    @GetMapping("/test-loadbalancer")
    public String testLoadBalancer() {
        // קריאה דרך Feign - פשוט וקריא!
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

    @GetMapping("/medications/{id}")
    public MedicationResponse getMedication(@PathVariable String id) {
        return medicalServiceClient.getMedicationById(id);
    }

    @GetMapping("/medications")
    public List<MedicationResponse> getAllMedications() {
        return medicalServiceClient.getAllMedications();
    }

    @GetMapping("/inventory/check/{medicineName}")
    public Boolean checkInventory(@PathVariable String medicineName) {
        return inventoryServiceClient.isInStock(medicineName);
    }
}
```

<div dir="rtl">

### בדיקה 3: שליחת בקשות מרובות

**test-loadbalancer.http:**

</div>

```http
### Test Load Balancing - Run multiple times
GET http://localhost:8082/api/appointments/test-loadbalancer
```

<div dir="rtl">

הרץ את הבקשה מספר פעמים ותראה תשובות מפורטים שונים:

</div>

```
Request 1: Medical Service running on port: 8081
Request 2: Medical Service running on port: 8091
Request 3: Medical Service running on port: 8092
Request 4: Medical Service running on port: 8081
Request 5: Medical Service running on port: 8091
...
```

<div dir="rtl">

### בדיקה 4: Script לבדיקת Load Balancing

</div>

```bash
#!/bin/bash
# test-loadbalancing.sh

echo "Testing Load Balancing - 10 requests"
echo "===================================="

for i in {1..10}
do
    echo "Request $i:"
    curl -s http://localhost:8082/api/appointments/test-loadbalancer
    echo ""
    sleep 0.5
done

echo "===================================="
echo "Check logs of each Medical Service instance"
```

<div dir="rtl">

### בדיקה 5: בדיקת Redundancy

1. **עצור** את Medical Service על port 8081
2. **שלח בקשות** - המערכת תמשיך לעבוד עם 8091 ו-8092
3. **הפעל מחדש** את 8081 - הוא יחזור אוטומטית ל-Load Balancing

---

## Eureka High Availability

### הפעלת מספר Eureka Servers

לסביבת Production מומלץ להריץ מספר Eureka Servers שמסנכרנים ביניהם.

**eureka-server-1/application.properties:**

</div>

```properties
spring.application.name=eureka-server
server.port=8761

eureka.instance.hostname=eureka-server-1
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.service-url.defaultZone=http://eureka-server-2:8762/eureka/,http://eureka-server-3:8763/eureka/
```

**eureka-server-2/application.properties:**

```properties
spring.application.name=eureka-server
server.port=8762

eureka.instance.hostname=eureka-server-2
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.service-url.defaultZone=http://eureka-server-1:8761/eureka/,http://eureka-server-3:8763/eureka/
```

**eureka-server-3/application.properties:**

```properties
spring.application.name=eureka-server
server.port=8763

eureka.instance.hostname=eureka-server-3
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.service-url.defaultZone=http://eureka-server-1:8761/eureka/,http://eureka-server-2:8762/eureka/
```

<div dir="rtl">

**עדכון השירותים להתחבר לכל Eureka Servers:**

</div>

```properties
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/,http://localhost:8762/eureka/,http://localhost:8763/eureka/
```

<div dir="rtl">

### תרשים Eureka High Availability

```mermaid
graph TB
    subgraph "Eureka Cluster"
        E1[Eureka Server 1<br/>Port: 8761]
        E2[Eureka Server 2<br/>Port: 8762]
        E3[Eureka Server 3<br/>Port: 8763]
    end
    
    subgraph "Microservices"
        MS[Medical Service]
        AS[Appointment Service]
        INV[Inventory Service]
    end
    
    E1 <-->|Sync| E2
    E2 <-->|Sync| E3
    E3 <-->|Sync| E1
    
    MS --> E1
    MS --> E2
    MS --> E3
    
    AS --> E1
    AS --> E2
    AS --> E3
    
    INV --> E1
    INV --> E2
    INV --> E3
```

---

## בעיות נפוצות ופתרונות

### בעיה 1: כל הבקשות הולכות לאותו Instance

**סיבה:** חסר @LoadBalanced על RestTemplate או WebClient

**פתרון:**

</div>

```java
@Bean
@LoadBalanced  // לא לשכוח!
public RestTemplate restTemplate() {
    return new RestTemplate();
}
```

<div dir="rtl">

### בעיה 2: Instance ID זהה לכל ה-Instances

**סיבה:** לא הוגדר instance-id ייחודי

**פתרון:**

</div>

```properties
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

<div dir="rtl">

### בעיה 3: שגיאת UnknownHostException

**סיבה:** שימוש בשם שירות במקום ב-URL מלא ללא @LoadBalanced

**פתרון:** ודא ש-@LoadBalanced מוגדר על RestTemplate/WebClient

### בעיה 4: Instance לא מופיע ב-Eureka

**סיבה:** השירות לא נרשם ב-Eureka

**פתרון:**

</div>

```properties
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
```

<div dir="rtl">

### בעיה 5: שגיאת BeanDefinitionOverrideException

**שגיאה:**

</div>

```
Invalid bean definition with name 'restTemplate'... A bean with that name has already been defined
```

<div dir="rtl">

**סיבה:** הגדרת RestTemplate Bean בשני מקומות (Application Class ו-Config Class)

**פתרון:** הגדר את ה-Bean **במקום אחד בלבד** - מומלץ ב-RestTemplateConfig.java

### בעיה 6: שגיאת Ribbon Property

**שגיאה:**

</div>

```
Configuration property 'spring.cloud.loadbalancer.ribbon.enabled' is not recognized
```

<div dir="rtl">

**סיבה:** שימוש בהגדרה של Ribbon שהוסר מ-Spring Cloud

**פתרון:** הסר את כל ההגדרות הקשורות ל-Ribbon והשתמש ב:

</div>

```properties
# נכון - Spring Boot 3.x
spring.cloud.loadbalancer.enabled=true
spring.cloud.loadbalancer.cache.enabled=true
```

<div dir="rtl">

### בעיה 7: שגיאת ClassCastException ב-RandomLoadBalancer

**שגיאה:**

</div>

```
ClassCastException: CachingServiceInstanceListSupplier cannot be cast to ObjectProvider
```

<div dir="rtl">

**סיבה:** שימוש ב-API ישן של RandomLoadBalancer

**פתרון:** השתמש ב-API החדש עם LoadBalancerClientFactory:

</div>

```java
@Bean
public ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(
        Environment environment,
        LoadBalancerClientFactory loadBalancerClientFactory) {
    
    String name = environment.getProperty(LoadBalancerClientFactory.PROPERTY_NAME);
    
    return new RandomLoadBalancer(
            loadBalancerClientFactory.getLazyProvider(name, ServiceInstanceListSupplier.class),
            name
    );
}
```

<div dir="rtl">

### בעיה 8: Ambiguous Mapping ב-Controller

**שגיאה:**

</div>

```
Ambiguous mapping. Cannot map 'medicationController' method getMedicationById to {GET [/api/medications/{id}]}
```

<div dir="rtl">

**סיבה:** שתי מתודות עם אותו URL mapping

**פתרון:** ודא שיש רק מתודה אחת עם @GetMapping("/{id}")

---

## טבלת סיכום Ports

| שירות | Instance | Port |
|-------|----------|------|
| Eureka Server | 1 | 8761 |
| Medical Service | 1 | 8081 |
| Medical Service | 2 | 8091 |
| Medical Service | 3 | 8092 |
| Appointment Service | 1 | 8082 |
| Inventory Service | 1 | 8083 |
| Inventory Service | 2 | 8093 |
| MongoDB | - | 27017 |
| MySQL (Appointment) | - | 3307 |
| MySQL (Inventory) | - | 3308 |

---

## סיכום

### מה למדנו:

1. **Load Balancing** - חלוקת עומס בין instances
2. **Redundancy** - יתירות למניעת נפילות
3. **הגדרת instances ב-IntelliJ** - 3 שיטות שונות
4. **שינויי קוד** - RestTemplate, WebClient, Feign עם @LoadBalanced
5. **אלגוריתמים** - Round Robin (מומלץ), Random (אופציונלי)
6. **Eureka HA** - מספר Eureka Servers

### מה הושג:

| רכיב | סטטוס |
|------|-------|
| Eureka Service Discovery | עובד |
| Medical Service x3 instances | 8081, 8091, 8092 |
| Load Balancing (Round Robin) | עובד |
| RestTemplate + @LoadBalanced | עובד |
| WebClient + @LoadBalanced | מוכן |
| Feign Clients | מוכן |

### צעדים הבאים:

1. הוסף Circuit Breaker עם Resilience4j
2. הוסף API Gateway
3. הוסף Distributed Tracing עם Zipkin
4. הוסף Monitoring עם Prometheus/Grafana

### קבצים לעדכון:

1. **application.properties** - הוספת eureka.instance.instance-id
2. **RestTemplateConfig.java** - הוספת @LoadBalanced
3. **WebClientConfig.java** - הוספת @LoadBalanced
4. **Feign Clients** - יצירת interfaces לשירותים
5. **DTOs** - הוספת @NoArgsConstructor ו-@AllArgsConstructor

### מבנה פרויקט מומלץ

</div>

```
appointment-service/
├── src/main/java/com/example/appointmentservice/
│   ├── AppointmentServiceApplication.java
│   ├── client/
│   │   ├── MedicalServiceClient.java      # Feign Interface
│   │   └── InventoryServiceClient.java    # Feign Interface
│   ├── config/
│   │   ├── RestTemplateConfig.java        # @LoadBalanced RestTemplate
│   │   └── WebClientConfig.java           # @LoadBalanced WebClient
│   ├── controller/
│   │   └── AppointmentController.java
│   ├── dto/
│   │   ├── MedicationResponse.java        # עם @NoArgsConstructor
│   │   ├── AppointmentRequest.java
│   │   └── AppointmentMedicationsDTO.java
│   ├── entity/
│   │   ├── Appointment.java
│   │   └── AppointmentMedications.java
│   ├── repository/
│   │   └── AppointmentRepository.java
│   └── service/
│       ├── AppointmentService.java           # RestTemplate
│       ├── AppointmentServiceWithWebClient.java  # WebClient
│       └── AppointmentServiceWithFeign.java      # Feign (מומלץ!)
└── src/main/resources/
    └── application.properties
```

<div dir="rtl">

---

## קישורים שימושיים

- Spring Cloud LoadBalancer: https://spring.io/guides/gs/spring-cloud-loadbalancer
- Eureka Documentation: https://cloud.spring.io/spring-cloud-netflix
- OpenFeign: https://spring.io/projects/spring-cloud-openfeign
- IntelliJ Run Configurations: https://www.jetbrains.com/help/idea/run-debug-configuration.html

</div>
