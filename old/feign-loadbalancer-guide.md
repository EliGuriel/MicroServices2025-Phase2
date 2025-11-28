<div dir="rtl">

-----

# מדריך מקיף: OpenFeign ו-Spring Cloud LoadBalancer

## תוכן עניינים

1. [הבנת הבעיה - למה צריך Feign ו-LoadBalancer](#1-הבנת-הבעיה)
2. [מהו OpenFeign - הסבר מעמיק](#2-מהו-openfeign)
3. [מהו Spring Cloud LoadBalancer - הסבר מעמיק](#3-מהו-spring-cloud-loadbalancer)
4. [ארכיטקטורה ועקרונות](#4-ארכיטקטורה-ועקרונות)
5. [התקנה והגדרות](#5-התקנה-והגדרות)
6. [כתיבת Feign Client](#6-כתיבת-feign-client)
7. [אינטגרציה עם Eureka](#7-אינטגרציה-עם-eureka)
8. [הגדרות מתקדמות](#8-הגדרות-מתקדמות)
9. [טיפול בשגיאות](#9-טיפול-בשגיאות)
10. [דוגמאות מעשיות](#10-דוגמאות-מעשיות)
11. [Best Practices](#11-best-practices)
12. [פתרון בעיות נפוצות](#12-פתרון-בעיות-נפוצות)

-----

## 1. הבנת הבעיה

### 1.1 האתגר בארכיטקטורת Microservices

בארכיטקטורת Microservices, האפליקציה מחולקת לשירותים קטנים ועצמאיים. כל שירות רץ בתהליך נפרד, לעתים על שרת נפרד, ומתקשר עם שירותים אחרים דרך הרשת (בדרך כלל HTTP/REST).

**הבעיות שצריך לפתור:**



```
+------------------------------------------------------------------+
                        האתגרים                                   
+------------------------------------------------------------------+
                                                                  
  1. תקשורת בין שירותים                                           
     - איך שירות A קורא לשירות B?                                 
     - מי בונה את ה-HTTP Request?                                 

                                                                  
  2. גילוי שירותים (Service Discovery)                           

     - מה קורה אם הכתובת משתנה?                                   
                                                                  
  3. חלוקת עומסים (Load Balancing)                                
     - אם יש 3 instances של שירות B, לאיזה לפנות?                 

                                                                  
  4. עמידות בתקלות (Fault Tolerance)                              
     - מה קורה אם instance אחד נפל?                               

                                                                  
+------------------------------------------------------------------+
```



### 1.2 הפתרון - Feign + LoadBalancer + Eureka

</div>

```mermaid
graph TB
    subgraph "הבעיה - ללא הכלים"
        A1[Service A] -->|צריך לדעת IP:Port| B1[Service B<br/>192.168.1.100:8081]
        A1 -->|מה אם נפל?| B2[Service B<br/>192.168.1.101:8081]
        A1 -->|לאיזה לפנות?| B3[Service B<br/>192.168.1.102:8081]
    end
```

```mermaid
graph TB
    subgraph "הפתרון - עם הכלים"
        A2[Service A<br/>+ Feign Client] -->|שם השירות בלבד| LB[LoadBalancer]
        LB -->|בוחר אוטומטית| E[Eureka]
        E -->|מחזיר instance זמין| B4[Service B Instance]
    end
```

<div dir="rtl">

| כלי | תפקיד | פותר את הבעיה |
|-----|-------|---------------|
| **Feign** | HTTP Client דקלרטיבי | תקשורת בין שירותים |
| **Eureka** | Service Registry | גילוי שירותים |
| **LoadBalancer** | חלוקת עומסים | בחירת instance מתאים |

-----

## 2. מהו OpenFeign

### 2.1 הגדרה

**OpenFeign** (או בקיצור Feign) הוא ספריית Java שמאפשרת לבצע קריאות HTTP לשירותים אחרים בצורה פשוטה ודקלרטיבית. במקום לכתוב קוד שבונה בקשות HTTP ידנית, מגדירים Interface עם Annotations והספרייה עושה את כל העבודה.

### 2.2 מה Feign עושה בפועל?



```
+------------------------------------------------------------------+
                    מה Feign עושה מאחורי הקלעים                     
+------------------------------------------------------------------+
                                                                  
  1. יוצר Proxy דינמי                                             
     - בזמן ריצה, Feign יוצר מימוש אוטומטי ל-Interface             
     - אין צורך לכתוב קוד מימוש                                   
                                                                  
  2. בונה HTTP Request                                            
     - קורא את ה-Annotations (@GetMapping, @PostMapping)          
     - בונה את ה-URL, Headers, Body                               
                                                                  
  3. ממיר אובייקטים ל-JSON (Encoding)                             
     - לוקח את הפרמטרים שהעברת                                    
     - ממיר אותם ל-JSON לשליחה                                    
                                                                  
  4. שולח את הבקשה                                                
     - משתמש ב-HTTP Client (Apache, OkHttp)                       
     - שולח לכתובת שהתקבלה מ-LoadBalancer                         
                                                                  
  5. מקבל תשובה וממיר חזרה (Decoding)                             
     - מקבל JSON מהשרת                                            
     - ממיר לאובייקט Java שהגדרת כטיפוס החזרה                     
                                                                  
  6. מטפל בשגיאות                                                 
     - אם יש שגיאת HTTP, זורק Exception מתאים                     
                                                                  
+------------------------------------------------------------------+
```



### 2.3 דוגמה - לפני ואחרי Feign

**ללא Feign - קוד ידני עם RestTemplate:**

</div>

```java
@Service
public class MedicationServiceWithoutFeign {
    
    private final RestTemplate restTemplate;
    private final String baseUrl = "http://medical-service"; // צריך LoadBalancer נפרד
    
    public MedicationResponse getMedicationById(String id) {
        // בניית URL ידנית
        String url = baseUrl + "/api/medications/" + id;
        
        // הגדרת Headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        
        // יצירת Request Entity
        HttpEntity<String> entity = new HttpEntity<>(headers);
        
        try {
            // שליחת הבקשה
            ResponseEntity<MedicationResponse> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                MedicationResponse.class
            );
            
            // החזרת התוצאה
            return response.getBody();
            
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Medication not found: " + id);
        } catch (RestClientException e) {
            throw new ServiceException("Error calling medical service: " + e.getMessage());
        }
    }
    
    // צריך לכתוב קוד דומה לכל endpoint...
}
```

<div dir="rtl">

**עם Feign - קוד דקלרטיבי:**

</div>

```java
// זה כל מה שצריך! Feign עושה את כל השאר
@FeignClient(name = "medical-service")
public interface MedicalServiceClient {
    
    @GetMapping("/api/medications/{id}")
    MedicationResponse getMedicationById(@PathVariable("id") String id);
}

// השימוש:
@Service
@RequiredArgsConstructor
public class MedicationServiceWithFeign {
    
    private final MedicalServiceClient client; // מוזרק אוטומטית
    
    public MedicationResponse getMedicationById(String id) {
        return client.getMedicationById(id); // קריאה פשוטה!
    }
}
```

<div dir="rtl">

### 2.4 איך Feign יודע לאן לשלוח?

</div>

```mermaid
sequenceDiagram
    participant Code as הקוד שלך
    participant Feign as Feign Proxy
    participant LB as LoadBalancer
    participant Eureka as Eureka Client
    participant Target as שירות היעד
    
    Note over Code,Target: השלבים בקריאת Feign
    
    Code->>Feign: getMedicationById("123")
    Note over Feign: 1. רואה @FeignClient(name="medical-service")
    
    Feign->>Feign: 2. בונה Request Template<br/>GET /api/medications/123
    
    Feign->>LB: 3. מבקש instance של "medical-service"
    
    LB->>Eureka: 4. מה ה-instances הרשומים?
    Eureka-->>LB: 5. [localhost:8081, localhost:8091, localhost:8092]
    
    LB->>LB: 6. בוחר instance (Round Robin)
    LB-->>Feign: 7. localhost:8091
    
    Feign->>Feign: 8. בונה URL מלא<br/>http://localhost:8091/api/medications/123
    
    Feign->>Target: 9. שולח HTTP GET
    Target-->>Feign: 10. JSON Response
    
    Feign->>Feign: 11. ממיר JSON ל-MedicationResponse
    Feign-->>Code: 12. מחזיר אובייקט Java
```

<div dir="rtl">

### 2.5 היתרונות של Feign



```
+------------------------------------------------------------------+
                      למה להשתמש ב-Feign?                          
+------------------------------------------------------------------+
                                                                  
  1. קוד נקי וקריא                                                
     - Interface פשוט עם Annotations                              
     - אין boilerplate code                                       
     - קל להבין מה ה-API עושה                                     
                                                                  
  2. אינטגרציה מובנית עם Spring Cloud                             
     - עובד עם Eureka לגילוי שירותים                              
     - עובד עם LoadBalancer לחלוקת עומסים                         
     - עובד עם Circuit Breaker לעמידות בתקלות                     
                                                                  
  3. שימוש ב-Annotations מוכרים                                   
     - אותם Annotations כמו Spring MVC                            
     - @GetMapping, @PostMapping, @PathVariable                   
     - אין צורך ללמוד syntax חדש                                  
                                                                  
  4. גמישות והרחבה                                                
     - ניתן להחליף Encoder/Decoder                                
     - ניתן להוסיף Interceptors                                   
     - ניתן להתאים לוגים וטיפול בשגיאות                           
                                                                  
  5. Type Safety                                                  
     - הגדרת טיפוסי החזרה ב-Interface                             
     - שגיאות קומפילציה במקום שגיאות ריצה                         
                                                                  
+------------------------------------------------------------------+
```



-----

## 3. מהו Spring Cloud LoadBalancer

### 3.1 הגדרה

**Spring Cloud LoadBalancer** הוא מנגנון לחלוקת עומסים בצד הלקוח (Client-Side Load Balancing). הוא מחליט לאיזה instance של שירות לשלוח כל בקשה, ומחלק את העומס בין כל ה-instances הזמינים.

### 3.2 מה הבעיה שהוא פותר?



```
+------------------------------------------------------------------+
                הבעיה - שירות עם מספר Instances                    
+------------------------------------------------------------------+

נניח שיש לנו:
- Medical Service רץ על 3 שרתים: 8081, 8091, 8092
- כל שרת יכול לטפל ב-100 בקשות בשנייה
- מגיעות 250 בקשות בשנייה

אפשרות 1: כל הבקשות לשרת אחד
+------------------+     +------------------+
|   250 requests   | --> | Server 8081      |
|                  |     | Overloaded! 250  |
+------------------+     +------------------+
                         | Server 8091      |
                         | Idle: 0          |
                         +------------------+
                         | Server 8092      |
                         | Idle: 0          |
                         +------------------+

תוצאה: שרת אחד קורס, שניים בטלים

אפשרות 2: עם Load Balancer
+------------------+     +------------------+
|   250 requests   | --> | Server 8081      |
|                  |     | Load: ~83        |
+------------------+     +------------------+
        |                | Server 8091      |
        +--------------> | Load: ~83        |
        |                +------------------+
        +--------------> | Server 8092      |
                         | Load: ~84        |
                         +------------------+

תוצאה: העומס מחולק שווה, כל השרתים עובדים
```



### 3.3 סוגי Load Balancing

</div>

```mermaid
graph TB
    subgraph "Server-Side Load Balancing"
        C1[Clients] --> HW[Hardware/Software<br/>Load Balancer<br/>nginx, HAProxy, AWS ELB]
        HW --> S1[Server 1]
        HW --> S2[Server 2]
        HW --> S3[Server 3]
    end
```

```mermaid
graph TB
    subgraph "Client-Side Load Balancing"
        C2[Client App<br/>עם LoadBalancer מובנה] --> S4[Server 1]
        C2 --> S5[Server 2]
        C2 --> S6[Server 3]
    end
```

<div dir="rtl">

| סוג | Server-Side | Client-Side |
|-----|-------------|-------------|
| **מיקום** | שרת נפרד/שירות | בתוך האפליקציה |
| **דוגמאות** | nginx, HAProxy, AWS ELB | Spring Cloud LoadBalancer |
| **יתרונות** | ניהול מרכזי, שקיפות ללקוח | אין נקודת כשל, גמישות |
| **חסרונות** | נקודת כשל בודדת, עלות | מורכבות בצד הלקוח |
| **שימוש** | מערכות מסורתיות | Microservices |

### 3.4 אלגוריתמי Load Balancing

**Round Robin (ברירת מחדל):**

</div>

```
+------------------------------------------------------------------+
                    Round Robin Algorithm                          
+------------------------------------------------------------------+
                                                                  
  רעיון: סיבוב לפי הסדר                                           
                                                                  
  Instances: [Server1, Server2, Server3]                          
  Counter: 0                                                      
                                                                  
  Request 1: counter=0, index = 0 % 3 = 0 --> Server1             
  Request 2: counter=1, index = 1 % 3 = 1 --> Server2             
  Request 3: counter=2, index = 2 % 3 = 2 --> Server3             
  Request 4: counter=3, index = 3 % 3 = 0 --> Server1 (חוזר)      
  Request 5: counter=4, index = 4 % 3 = 1 --> Server2             
  ...                                                             
                                                                  
  יתרון: חלוקה שווה, צפוי, פשוט למימוש                            
  חיסרון: לא מתחשב בעומס האמיתי של כל שרת                         
                                                                  
+------------------------------------------------------------------+
```

```mermaid
graph LR
    subgraph "Round Robin Flow"
        R1[Request 1] --> S1[Server 1]
        R2[Request 2] --> S2[Server 2]
        R3[Request 3] --> S3[Server 3]
        R4[Request 4] --> S1
        R5[Request 5] --> S2
        R6[Request 6] --> S3
    end
```

<div dir="rtl">

**Random:**

</div>

```
+------------------------------------------------------------------+
                      Random Algorithm                             
+------------------------------------------------------------------+
                                                                  
  רעיון: בחירה אקראית                                             
                                                                  
  Instances: [Server1, Server2, Server3]                          
                                                                  
  Request 1: random(3) = 2 --> Server3                            
  Request 2: random(3) = 0 --> Server1                            
  Request 3: random(3) = 2 --> Server3                            
  Request 4: random(3) = 1 --> Server2                            
  Request 5: random(3) = 0 --> Server1                            
  ...                                                             
                                                                  
  יתרון: פשוט, מתפלג שווה על פני זמן                              
  חיסרון: עלול להיות לא אחיד בטווח קצר                            
                                                                  
+------------------------------------------------------------------+
```

<div dir="rtl">

### 3.5 איך LoadBalancer עובד עם Eureka

</div>

```mermaid
sequenceDiagram
    participant App as האפליקציה
    participant LB as LoadBalancer
    participant Cache as Local Cache
    participant Eureka as Eureka Server
    
    Note over App,Eureka: אתחול - טעינת Registry
    App->>Eureka: הרשם + קבל רשימת שירותים
    Eureka-->>Cache: רשימת instances לכל שירות
    Note over Cache: מתעדכן כל 30 שניות
    
    Note over App,Eureka: בקשה 1
    App->>LB: צריך instance של "medical-service"
    LB->>Cache: מה ה-instances?
    Cache-->>LB: [8081, 8091, 8092]
    LB->>LB: Round Robin: בחר 8081
    LB-->>App: localhost:8081
    
    Note over App,Eureka: בקשה 2
    App->>LB: צריך instance של "medical-service"
    LB->>Cache: מה ה-instances?
    Cache-->>LB: [8081, 8091, 8092]
    LB->>LB: Round Robin: בחר 8091
    LB-->>App: localhost:8091
    
    Note over App,Eureka: עדכון תקופתי
    Eureka-->>Cache: עדכון: 8081 נפל, נשארו [8091, 8092]
    
    Note over App,Eureka: בקשה 3
    App->>LB: צריך instance של "medical-service"
    LB->>Cache: מה ה-instances?
    Cache-->>LB: [8091, 8092]
    LB->>LB: Round Robin: בחר 8091
    LB-->>App: localhost:8091
```

<div dir="rtl">

### 3.6 היתרונות של Client-Side Load Balancing



```
+------------------------------------------------------------------+
              למה Client-Side Load Balancing?                      
+------------------------------------------------------------------+
                                                                  
  1. אין נקודת כשל בודדת (Single Point of Failure)                
     - אם Load Balancer מרכזי נופל, הכל נופל                       
     - ב-Client-Side, כל לקוח עצמאי                               
                                                                  
  2. ביצועים טובים יותר                                           
     - אין hop נוסף דרך Load Balancer מרכזי                       
     - הלקוח פונה ישירות לשרת                                     
                                                                  
  3. גמישות                                                       
     - כל שירות יכול להגדיר אסטרטגיה שונה                         
     - קל להתאים לצרכים ספציפיים                                  
                                                                  
  4. חיסכון בעלויות                                               
     - אין צורך בשרת Load Balancer נפרד                           
     - אין צורך ברישיון לתוכנת LB                                 
                                                                  
  5. מתאים ל-Microservices                                        
     - כל שירות מכיר את השירותים שהוא צריך                        
     - אינטגרציה טבעית עם Service Discovery                       
                                                                  
+------------------------------------------------------------------+
```



### 3.7 ההיסטוריה - מ-Ribbon ל-Spring Cloud LoadBalancer



```
+------------------------------------------------------------------+
                         היסטוריה                                  
+------------------------------------------------------------------+
                                                                  
  2012-2018: Netflix Ribbon                                       
  - פותח על ידי Netflix                                           
  - היה ברירת המחדל ב-Spring Cloud                                
  - תמיכה רחבה ותיעוד מקיף                                        
                                                                  
  2018: Netflix מפסיק פיתוח                                       
  - Ribbon הועבר ל-Maintenance Mode                               
  - לא יתווספו פיצ'רים חדשים                                      
                                                                  
  2020+: Spring Cloud LoadBalancer                                
  - פותח על ידי צוות Spring                                       
  - מחליף את Ribbon כברירת מחדל                                   
  - קל יותר, מודרני יותר                                          
  - תמיכה ב-Reactive (WebFlux)                                    
                                                                  
  היום:                                                           
  - Spring Cloud LoadBalancer = ברירת מחדל                        
  - Ribbon = deprecated, לא מומלץ לשימוש                          
                                                                  
+------------------------------------------------------------------+
```



-----

## 4. ארכיטקטורה ועקרונות

### 4.1 איך הכל עובד ביחד - Feign + LoadBalancer + Eureka

### 4.1 השוואת Feign לחלופות





| קריטריון | OpenFeign | RestTemplate | WebClient |
|:---------|:---------:|:------------:|:---------:|
| סגנון | Declarative | Imperative | Reactive |
| קוד נדרש | מינימלי | בינוני | בינוני |
| Load Balancing | מובנה | ידני | ידני |
| Async Support | לא | לא | כן |
| קריאות | פשוט מאוד | פשוט | מורכב יותר |
| Spring Cloud | אינטגרציה מלאה | חלקית | חלקית |




### 4.2 תרשים ארכיטקטורה כולל

</div>

```mermaid
graph TB
    subgraph "Application Layer"
        A[Service Class] --> B[Feign Client Interface]
    end
    
    subgraph "Feign Proxy Layer"
        B --> C[Dynamic Proxy]
        C --> D[Request Template]
        D --> E[Encoder]
    end
    
    subgraph "Load Balancer Layer"
        E --> F[Spring Cloud LoadBalancer]
        F --> G[Service Discovery - Eureka]
        G --> H{Instance Selection}
    end
    
    subgraph "HTTP Layer"
        H --> I1[Instance 1]
        H --> I2[Instance 2]
        H --> I3[Instance 3]
    end
    
    subgraph "Response Processing"
        I1 & I2 & I3 --> J[HTTP Response]
        J --> K[Decoder]
        K --> L[Return to Caller]
    end
```

<div dir="rtl">

### 4.3 רכיבי Feign

</div>

```mermaid
graph LR
    subgraph "Feign Components"
        A[Contract] --> B[Encoder]
        B --> C[Decoder]
        C --> D[ErrorDecoder]
        D --> E[Logger]
        E --> F[Client]
        F --> G[Retryer]
    end
```

<div dir="rtl">

| רכיב | תפקיד |
|------|-------|
| **Contract** | מפרש את ה-Annotations על ה-Interface |
| **Encoder** | ממיר אובייקטים ל-Request Body (JSON) |
| **Decoder** | ממיר Response Body לאובייקטים |
| **ErrorDecoder** | מטפל בשגיאות HTTP |
| **Logger** | מתעד את הבקשות והתשובות |
| **Client** | מבצע את קריאת ה-HTTP בפועל |
| **Retryer** | מנסה שוב במקרה של כשלון |

### 4.4 זרימת בקשה מלאה

</div>

```mermaid
sequenceDiagram
    participant S as Service
    participant F as Feign Proxy
    participant E as Encoder
    participant LB as LoadBalancer
    participant EU as Eureka
    participant T as Target Service
    participant D as Decoder
    
    S->>F: Call interface method
    F->>F: Create RequestTemplate
    F->>E: Encode request body
    E-->>F: Encoded body
    F->>LB: Send request
    LB->>EU: Get service instances
    EU-->>LB: Instance list
    LB->>LB: Select instance (Round Robin)
    LB->>T: HTTP Request
    T-->>LB: HTTP Response
    LB-->>F: Response
    F->>D: Decode response body
    D-->>F: Java Object
    F-->>S: Return result
```

<div dir="rtl">

-----

## 5. התקנה והגדרות

### 5.1 תלויות Maven

</div>

```xml
<!-- pom.xml -->
<properties>
    <java.version>21</java.version>
    <spring-cloud.version>2024.0.0</spring-cloud.version>
</properties>

<dependencies>
    <!-- Spring Boot Web -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    
    <!-- OpenFeign -->
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-openfeign</artifactId>
    </dependency>
    
    <!-- Eureka Client (for Service Discovery) -->
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
    </dependency>
    
    <!-- Spring Cloud LoadBalancer (included with Eureka, but can be explicit) -->
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-loadbalancer</artifactId>
    </dependency>
</dependencies>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>${spring-cloud.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

<div dir="rtl">

### 5.2 הפעלת Feign באפליקציה

</div>

```java
package com.example.myservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient    // מפעיל את האינטגרציה עם Eureka
@EnableFeignClients       // מפעיל את Feign - סורק ומאתחל את כל ה-Feign Clients
public class MyServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MyServiceApplication.class, args);
    }
}
```

<div dir="rtl">

### 5.3 הגדרות application.properties

</div>

```properties
# Application
spring.application.name=my-service
server.port=8080

# Eureka Configuration
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.preferIpAddress=true
eureka.instance.instance-id=${spring.application.name}:${server.port}

# Feign Configuration
spring.cloud.openfeign.client.config.default.connect-timeout=5000
spring.cloud.openfeign.client.config.default.read-timeout=5000
spring.cloud.openfeign.client.config.default.logger-level=full

# Logging for Feign (DEBUG level to see requests)
logging.level.com.example.myservice.client=DEBUG
```

<div dir="rtl">

-----

## 6. כתיבת Feign Client

### 6.1 מבנה בסיסי

</div>

```java
package com.example.myservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

// name = שם השירות כפי שרשום ב-Eureka
@FeignClient(name = "target-service")
public interface TargetServiceClient {
    
    @GetMapping("/api/resource")
    List<ResourceDto> getAllResources();
    
    @GetMapping("/api/resource/{id}")
    ResourceDto getResourceById(@PathVariable("id") Long id);
    
    @PostMapping("/api/resource")
    ResourceDto createResource(@RequestBody ResourceDto resource);
    
    @PutMapping("/api/resource/{id}")
    ResourceDto updateResource(@PathVariable("id") Long id, @RequestBody ResourceDto resource);
    
    @DeleteMapping("/api/resource/{id}")
    void deleteResource(@PathVariable("id") Long id);
}
```

<div dir="rtl">

### 6.2 Annotations נתמכים

</div>

```java
@FeignClient(name = "example-service")
public interface ExampleClient {
    
    // === HTTP Methods ===
    
    @GetMapping("/path")
    Object get();
    
    @PostMapping("/path")
    Object post(@RequestBody Object body);
    
    @PutMapping("/path/{id}")
    Object put(@PathVariable("id") Long id, @RequestBody Object body);
    
    @DeleteMapping("/path/{id}")
    void delete(@PathVariable("id") Long id);
    
    @PatchMapping("/path/{id}")
    Object patch(@PathVariable("id") Long id, @RequestBody Object body);
    
    // === Path Variables ===
    
    @GetMapping("/users/{userId}/orders/{orderId}")
    Order getOrder(
        @PathVariable("userId") Long userId,
        @PathVariable("orderId") Long orderId
    );
    
    // === Query Parameters ===
    
    @GetMapping("/search")
    List<Item> search(
        @RequestParam("query") String query,
        @RequestParam("page") int page,
        @RequestParam("size") int size
    );
    
    // === Optional Query Parameters ===
    
    @GetMapping("/filter")
    List<Item> filter(
        @RequestParam(value = "category", required = false) String category,
        @RequestParam(value = "minPrice", required = false) Double minPrice
    );
    
    // === Headers ===
    
    @GetMapping("/secure")
    Object secureEndpoint(@RequestHeader("Authorization") String token);
    
    @GetMapping("/custom-header")
    Object withCustomHeader(@RequestHeader("X-Custom-Header") String customValue);
    
    // === Request Body ===
    
    @PostMapping("/create")
    Response create(@RequestBody CreateRequest request);
    
    // === Multiple Parameters ===
    
    @PostMapping("/complex/{id}")
    Response complexCall(
        @PathVariable("id") Long id,
        @RequestParam("action") String action,
        @RequestHeader("Authorization") String auth,
        @RequestBody RequestDto body
    );
}
```

<div dir="rtl">

### 6.3 דוגמה מלאה - Medical Service Client

</div>

```java
package com.example.appointmentservice.client;

import com.example.appointmentservice.dto.MedicationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * Feign Client for Medical Service
 * 
 * name: שם השירות כפי שרשום ב-Eureka Server
 * Feign ישתמש ב-Eureka כדי לגלות את כתובות ה-instances
 * ו-LoadBalancer כדי לבחור instance
 */
@FeignClient(name = "medical-service")
public interface MedicalServiceClient {
    
    /**
     * Health check endpoint
     * GET http://medical-service/api/medications/health
     */
    @GetMapping("/api/medications/health")
    String healthCheck();
    
    /**
     * Get medication by ID
     * GET http://medical-service/api/medications/{id}
     * 
     * @param id - MongoDB document ID
     * @return MedicationResponse DTO
     */
    @GetMapping("/api/medications/{id}")
    MedicationResponse getMedicationById(@PathVariable("id") String id);
    
    /**
     * Get all medications
     * GET http://medical-service/api/medications
     * 
     * @return List of all medications
     */
    @GetMapping("/api/medications")
    List<MedicationResponse> getAllMedications();
    
    /**
     * Get only available medications
     * GET http://medical-service/api/medications/available
     * 
     * @return List of available medications
     */
    @GetMapping("/api/medications/available")
    List<MedicationResponse> getAvailableMedications();
}
```

<div dir="rtl">

### 6.4 דוגמה מלאה - Inventory Service Client

</div>

```java
package com.example.appointmentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * Feign Client for Inventory Service
 * 
 * name: חייב להתאים בדיוק ל-spring.application.name של שירות המלאי
 */
@FeignClient(name = "medical-inventory-service")
public interface InventoryServiceClient {

    /**
     * Health check
     */
    @GetMapping("/api/inventory/health")
    String healthCheck();

    /**
     * Check if medication is in stock
     * 
     * @param medicineName - שם התרופה
     * @return true אם יש במלאי, false אחרת
     */
    @GetMapping("/api/inventory/check/{medicineName}")
    Boolean isInStock(@PathVariable("medicineName") String medicineName);
    
    /**
     * Get inventory details by medicine name
     * 
     * @param medicineName - שם התרופה
     * @return Object containing inventory details
     */
    @GetMapping("/api/inventory/byName/{medicineName}")
    Object getInventory(@PathVariable("medicineName") String medicineName);
    
    /**
     * Update inventory quantity
     * 
     * @param medicineName - שם התרופה
     * @param quantity - כמות חדשה
     */
    @PutMapping("/api/inventory/{medicineName}")
    Object updateInventory(
            @PathVariable("medicineName") String medicineName,
            @RequestParam("quantity") Integer quantity
    );
    
    /**
     * Check availability with quantity
     * 
     * @param medicationId - מזהה התרופה
     * @param quantity - כמות נדרשת
     * @return true אם הכמות זמינה
     */
    @GetMapping("/api/inventory/check-availability/{medicationId}")
    Boolean checkAvailability(
            @PathVariable("medicationId") String medicationId,
            @RequestParam("quantity") int quantity
    );
}
```

<div dir="rtl">

### 6.5 שימוש ב-Feign Client

</div>

```java
package com.example.appointmentservice.service;

import com.example.appointmentservice.client.MedicalServiceClient;
import com.example.appointmentservice.client.InventoryServiceClient;
import com.example.appointmentservice.dto.MedicationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentServiceWithFeign {
    
    // Feign Clients מוזרקים כמו כל Bean אחר
    private final MedicalServiceClient medicalServiceClient;
    private final InventoryServiceClient inventoryServiceClient;
    
    /**
     * קריאה לשירות התרופות - Feign מטפל בכל הלוגיקה:
     * 1. פניה ל-Eureka לקבלת רשימת instances
     * 2. בחירת instance באמצעות LoadBalancer
     * 3. בניית ה-HTTP Request
     * 4. שליחה וקבלת תשובה
     * 5. המרת ה-JSON לאובייקט Java
     */
    public MedicationResponse getMedication(String medicationId) {
        log.info("Fetching medication: {} using Feign", medicationId);
        
        // הקריאה נראית כמו קריאה למתודה רגילה
        // אבל בפועל היא קריאת HTTP לשירות אחר
        MedicationResponse response = medicalServiceClient.getMedicationById(medicationId);
        
        log.info("Received medication: {}", response);
        return response;
    }
    
    public List<MedicationResponse> getAllMedications() {
        log.info("Fetching all medications using Feign");
        return medicalServiceClient.getAllMedications();
    }
    
    public boolean checkInventory(String medicineName) {
        log.info("Checking inventory for: {}", medicineName);
        
        // Feign מחזיר Boolean - אנחנו מטפלים ב-null safety
        Boolean isInStock = inventoryServiceClient.isInStock(medicineName);
        return Boolean.TRUE.equals(isInStock);
    }
    
    public String checkAllServicesHealth() {
        StringBuilder sb = new StringBuilder();
        
        try {
            String medicalHealth = medicalServiceClient.healthCheck();
            sb.append("Medical Service: ").append(medicalHealth).append("\n");
        } catch (Exception e) {
            sb.append("Medical Service: DOWN - ").append(e.getMessage()).append("\n");
        }
        
        try {
            String inventoryHealth = inventoryServiceClient.healthCheck();
            sb.append("Inventory Service: ").append(inventoryHealth).append("\n");
        } catch (Exception e) {
            sb.append("Inventory Service: DOWN - ").append(e.getMessage()).append("\n");
        }
        
        return sb.toString();
    }
}
```

<div dir="rtl">

-----

## 7. אינטגרציה עם Eureka

### 7.1 זרימת עבודה מלאה

</div>

```mermaid
graph TB
    subgraph "Service Registration"
        MS[Medical Service<br/>8081, 8091, 8092] -->|Register| E[Eureka Server<br/>8761]
        IS[Inventory Service<br/>8083, 8093] -->|Register| E
        AS[Appointment Service<br/>8082] -->|Register| E
    end
    
    subgraph "Service Discovery"
        AS -->|1. Fetch Registry| E
        E -->|2. Return Instances| AS
    end
    
    subgraph "Load Balanced Call"
        AS -->|3. Select via LB| LB[LoadBalancer]
        LB -->|4. Route to| MS
    end
```

<div dir="rtl">

### 7.2 התהליך המלא

</div>

```mermaid
sequenceDiagram
    participant AS as Appointment Service
    participant FC as Feign Client
    participant EC as Eureka Client
    participant ES as Eureka Server
    participant LB as LoadBalancer
    participant MS as Medical Service
    
    Note over AS,MS: Application Startup
    AS->>EC: Initialize Eureka Client
    EC->>ES: Register service
    EC->>ES: Fetch registry (every 30s)
    ES-->>EC: Registry data cached locally
    
    Note over AS,MS: Runtime - API Call
    AS->>FC: medicalServiceClient.getAllMedications()
    FC->>FC: Intercept call, extract service name
    FC->>LB: Resolve "medical-service"
    LB->>EC: Get instances from local cache
    EC-->>LB: [8081, 8091, 8092]
    LB->>LB: Apply Round Robin
    LB-->>FC: Selected: 8091
    FC->>FC: Build: GET http://localhost:8091/api/medications
    FC->>MS: HTTP GET Request
    MS-->>FC: JSON Response
    FC->>FC: Decode JSON to List<MedicationResponse>
    FC-->>AS: Return List<MedicationResponse>
```

<div dir="rtl">

### 7.3 חשיבות שם השירות

</div>

```
+---------------------------+----------------------------------+
 Eureka Registration        Feign Client                     
+---------------------------+----------------------------------+
 spring.application.name    @FeignClient(name = "...")       
 = medical-service          name = "medical-service"         
+---------------------------+----------------------------------+
                                                              
  השמות חייבים להיות זהים לחלוטין!                            
                                                              
+--------------------------------------------------------------+
```

```properties
# Medical Service - application.properties
spring.application.name=medical-service
```

```java
// Appointment Service - FeignClient
@FeignClient(name = "medical-service")  // חייב להתאים!
public interface MedicalServiceClient {
    // ...
}
```

<div dir="rtl">

-----

## 8. הגדרות מתקדמות

### 8.1 הגדרות Timeout

</div>

```properties
# application.properties

# הגדרות ברירת מחדל לכל Feign Clients
spring.cloud.openfeign.client.config.default.connect-timeout=5000
spring.cloud.openfeign.client.config.default.read-timeout=5000

# הגדרות ספציפיות לשירות מסוים
spring.cloud.openfeign.client.config.medical-service.connect-timeout=3000
spring.cloud.openfeign.client.config.medical-service.read-timeout=10000

spring.cloud.openfeign.client.config.medical-inventory-service.connect-timeout=2000
spring.cloud.openfeign.client.config.medical-inventory-service.read-timeout=5000
```

<div dir="rtl">

### 8.2 הגדרות Logging

</div>

```properties
# רמות Logging אפשריות:
# NONE - ללא logging (ברירת מחדל)
# BASIC - רק method, URL, status, זמן
# HEADERS - BASIC + headers
# FULL - הכל כולל body

spring.cloud.openfeign.client.config.default.logger-level=full

# הפעלת DEBUG logging לחבילת ה-clients
logging.level.com.example.myservice.client=DEBUG
```

```java
// או בקוד:
@Configuration
public class FeignConfig {
    
    @Bean
    Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }
}
```

<div dir="rtl">

### 8.3 הגדרות Retry

</div>

```java
package com.example.config;

import feign.Retryer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignRetryConfig {
    
    /**
     * הגדרת Retry mechanism
     * 
     * period: זמן המתנה התחלתי (100ms)
     * maxPeriod: זמן המתנה מקסימלי (1 second)
     * maxAttempts: מספר ניסיונות מקסימלי (3)
     */
    @Bean
    public Retryer retryer() {
        return new Retryer.Default(100, 1000, 3);
    }
    
    /**
     * ביטול Retry (ברירת מחדל)
     */
    @Bean
    public Retryer noRetry() {
        return Retryer.NEVER_RETRY;
    }
}
```

<div dir="rtl">

### 8.4 Custom Request Interceptor

</div>

```java
package com.example.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignInterceptorConfig {
    
    /**
     * Interceptor שמוסיף Headers לכל בקשה
     */
    @Bean
    public RequestInterceptor requestInterceptor() {
        return new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate template) {
                // הוספת Header קבוע
                template.header("X-Service-Name", "appointment-service");
                
                // הוספת Correlation ID לצורך tracing
                template.header("X-Correlation-ID", generateCorrelationId());
                
                // הוספת Authorization אם נדרש
                // template.header("Authorization", "Bearer " + getToken());
            }
            
            private String generateCorrelationId() {
                return java.util.UUID.randomUUID().toString();
            }
        };
    }
}
```

<div dir="rtl">

### 8.5 Custom Encoder/Decoder

</div>

```java
package com.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import feign.codec.Decoder;
import feign.codec.Encoder;
import feign.jackson.JacksonDecoder;
import feign.jackson.JacksonEncoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignCodecConfig {
    
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        // תמיכה ב-Java 8 Date/Time
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
    
    @Bean
    public Encoder feignEncoder(ObjectMapper objectMapper) {
        return new JacksonEncoder(objectMapper);
    }
    
    @Bean
    public Decoder feignDecoder(ObjectMapper objectMapper) {
        return new JacksonDecoder(objectMapper);
    }
}
```

<div dir="rtl">

-----

## 9. טיפול בשגיאות

### 9.1 סוגי שגיאות ב-Feign

</div>

```mermaid
graph TD
    A[Feign Exception] --> B{Exception Type}
    B --> C[FeignException]
    B --> D[RetryableException]
    B --> E[DecodeException]
    
    C --> C1[FeignException.NotFound - 404]
    C --> C2[FeignException.BadRequest - 400]
    C --> C3[FeignException.InternalServerError - 500]
    C --> C4[FeignException.ServiceUnavailable - 503]
    
    D --> D1[Connection Timeout]
    D --> D2[Read Timeout]
    
    E --> E1[JSON Parse Error]
    E --> E2[Type Mismatch]
```

<div dir="rtl">

### 9.2 Custom Error Decoder

</div>

```java
package com.example.config;

import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;

@Slf4j
public class CustomErrorDecoder implements ErrorDecoder {
    
    private final ErrorDecoder defaultDecoder = new Default();
    
    @Override
    public Exception decode(String methodKey, Response response) {
        HttpStatus status = HttpStatus.valueOf(response.status());
        
        log.error("Feign error - Method: {}, Status: {}, Reason: {}", 
                methodKey, status.value(), response.reason());
        
        switch (status) {
            case NOT_FOUND:
                return new ResourceNotFoundException(
                    "Resource not found: " + extractMessage(response)
                );
                
            case BAD_REQUEST:
                return new BadRequestException(
                    "Bad request: " + extractMessage(response)
                );
                
            case SERVICE_UNAVAILABLE:
                return new ServiceUnavailableException(
                    "Service unavailable: " + methodKey
                );
                
            case INTERNAL_SERVER_ERROR:
                return new ServiceException(
                    "Internal error in: " + methodKey
                );
                
            default:
                return defaultDecoder.decode(methodKey, response);
        }
    }
    
    private String extractMessage(Response response) {
        try {
            if (response.body() != null) {
                return feign.Util.toString(response.body().asReader());
            }
        } catch (Exception e) {
            log.warn("Could not extract error message", e);
        }
        return "Unknown error";
    }
}

// Custom Exceptions
class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}

class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}

class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}

class ServiceException extends RuntimeException {
    public ServiceException(String message) {
        super(message);
    }
}
```

<div dir="rtl">

### 9.3 רישום ה-Error Decoder

</div>

```java
@Configuration
public class FeignConfig {
    
    @Bean
    public ErrorDecoder errorDecoder() {
        return new CustomErrorDecoder();
    }
}
```

<div dir="rtl">

### 9.4 טיפול בשגיאות בשירות

</div>

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentServiceWithFeign {
    
    private final MedicalServiceClient medicalServiceClient;
    
    public MedicationResponse getMedicationSafely(String id) {
        try {
            return medicalServiceClient.getMedicationById(id);
            
        } catch (FeignException.NotFound e) {
            log.warn("Medication not found: {}", id);
            throw new ResourceNotFoundException("Medication not found: " + id);
            
        } catch (FeignException.ServiceUnavailable e) {
            log.error("Medical service unavailable");
            throw new ServiceUnavailableException("Medical service is currently unavailable");
            
        } catch (FeignException e) {
            log.error("Feign error calling medical service: {}", e.getMessage());
            throw new ServiceException("Error communicating with medical service");
            
        } catch (Exception e) {
            log.error("Unexpected error: {}", e.getMessage());
            throw new RuntimeException("Unexpected error occurred");
        }
    }
    
    /**
     * גישה עם Fallback - החזרת ערך ברירת מחדל במקרה של שגיאה
     */
    public List<MedicationResponse> getAllMedicationsWithFallback() {
        try {
            return medicalServiceClient.getAllMedications();
        } catch (Exception e) {
            log.warn("Failed to fetch medications, returning empty list: {}", e.getMessage());
            return List.of(); // החזרת רשימה ריקה במקום Exception
        }
    }
    
    /**
     * בדיקה עם ערך ברירת מחדל
     */
    public boolean isInStockSafely(String medicineName) {
        try {
            Boolean result = inventoryServiceClient.isInStock(medicineName);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.warn("Failed to check stock for {}, assuming not in stock", medicineName);
            return false; // ברירת מחדל: לא במלאי
        }
    }
}
```

<div dir="rtl">

-----

## 10. דוגמאות מעשיות

### 10.1 Controller מלא עם Feign

</div>

```java
package com.example.appointmentservice.controller;

import com.example.appointmentservice.client.MedicalServiceClient;
import com.example.appointmentservice.client.InventoryServiceClient;
import com.example.appointmentservice.dto.MedicationResponse;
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
    
    @Value("${server.port}")
    private String serverPort;
    
    // ===== Health Checks =====
    
    @GetMapping("/health")
    public String health() {
        return "Appointment Service running on port: " + serverPort;
    }
    
    @GetMapping("/health/all")
    public String healthAll() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== System Health Check ===\n");
        sb.append("Appointment Service: ").append(serverPort).append(" - OK\n");
        
        // Medical Service
        try {
            String medical = medicalServiceClient.healthCheck();
            sb.append("Medical Service: ").append(medical).append(" - OK\n");
        } catch (Exception e) {
            sb.append("Medical Service: DOWN - ").append(e.getMessage()).append("\n");
        }
        
        // Inventory Service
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
        // כל קריאה עשויה להגיע לinstance אחר
        String response = medicalServiceClient.healthCheck();
        log.info("Load balanced response: {}", response);
        return response;
    }
    
    // ===== Medical Service Operations =====
    
    @GetMapping("/medications")
    public List<MedicationResponse> getAllMedications() {
        return appointmentServiceWithFeign.getAllMedications();
    }
    
    @GetMapping("/medications/{id}")
    public MedicationResponse getMedication(@PathVariable String id) {
        return appointmentServiceWithFeign.getMedication(id);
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

### 10.2 דיאגרמת מחלקות

</div>

```mermaid
classDiagram
    class AppointmentController {
        -MedicalServiceClient medicalServiceClient
        -InventoryServiceClient inventoryServiceClient
        -AppointmentServiceWithFeign appointmentServiceWithFeign
        +health() String
        +healthAll() String
        +testLoadBalancer() String
        +getAllMedications() List
        +getMedication(id) MedicationResponse
        +checkInventory(name) Boolean
    }
    
    class AppointmentServiceWithFeign {
        -MedicalServiceClient medicalServiceClient
        -InventoryServiceClient inventoryServiceClient
        +getMedication(id) MedicationResponse
        +getAllMedications() List
        +checkInventory(name) boolean
    }
    
    class MedicalServiceClient {
        <<interface>>
        +healthCheck() String
        +getMedicationById(id) MedicationResponse
        +getAllMedications() List
        +getAvailableMedications() List
    }
    
    class InventoryServiceClient {
        <<interface>>
        +healthCheck() String
        +isInStock(name) Boolean
        +getInventory(name) Object
        +updateInventory(name, qty) Object
    }
    
    AppointmentController --> AppointmentServiceWithFeign
    AppointmentController --> MedicalServiceClient
    AppointmentController --> InventoryServiceClient
    AppointmentServiceWithFeign --> MedicalServiceClient
    AppointmentServiceWithFeign --> InventoryServiceClient
```

<div dir="rtl">

-----

## 11. Best Practices

### 11.1 כללים לכתיבת Feign Clients

</div>

```
+-----------------------------------------------------------------------+
 DO                                     DON'T                          
+---------------------------------------+--------------------------------+
 Use specific return types              Return raw Object              
 Handle exceptions properly             Let exceptions propagate       
 Use @PathVariable("name") explicitly   Rely on parameter name         
 Set reasonable timeouts                Use default infinite timeout   
 Log Feign calls in DEBUG               Log in FULL in production      
 Group related endpoints                One method per interface       
 Use DTOs for request/response          Use Entity classes directly    
+-----------------------------------------------------------------------+
```

<div dir="rtl">

### 11.2 מבנה חבילות מומלץ

</div>

```
src/main/java/com/example/myservice/
    |
    +-- client/                      # Feign Clients
    |   +-- MedicalServiceClient.java
    |   +-- InventoryServiceClient.java
    |
    +-- config/                      # Configuration
    |   +-- FeignConfig.java
    |   +-- LoadBalancerConfig.java
    |
    +-- dto/                         # Data Transfer Objects
    |   +-- MedicationResponse.java
    |   +-- InventoryItemResponse.java
    |
    +-- exception/                   # Custom Exceptions
    |   +-- CustomErrorDecoder.java
    |   +-- ServiceException.java
    |
    +-- service/                     # Business Logic
    |   +-- MyService.java
    |
    +-- controller/                  # REST Controllers
        +-- MyController.java
```

<div dir="rtl">

### 11.3 Naming Conventions

</div>

```java
// Feign Client naming
@FeignClient(name = "medical-service")      // kebab-case - מתאים ל-spring.application.name
public interface MedicalServiceClient {}     // PascalCase + "Client" suffix

// Methods naming - match the target endpoint
@GetMapping("/api/medications/{id}")
MedicationResponse getMedicationById(...);   // get + Entity + By + Field

@GetMapping("/api/medications")
List<MedicationResponse> getAllMedications(); // getAll + Entity (plural)

@PostMapping("/api/medications")
MedicationResponse createMedication(...);    // create + Entity

@PutMapping("/api/medications/{id}")
MedicationResponse updateMedication(...);    // update + Entity

@DeleteMapping("/api/medications/{id}")
void deleteMedication(...);                  // delete + Entity
```

<div dir="rtl">

### 11.4 הגדרות Timeout מומלצות

</div>

```properties
# Development
spring.cloud.openfeign.client.config.default.connect-timeout=5000
spring.cloud.openfeign.client.config.default.read-timeout=10000

# Production - stricter
spring.cloud.openfeign.client.config.default.connect-timeout=2000
spring.cloud.openfeign.client.config.default.read-timeout=5000

# Long-running operations
spring.cloud.openfeign.client.config.report-service.read-timeout=30000
```

<div dir="rtl">

-----

## 12. פתרון בעיות נפוצות

### 12.1 בעיה: Load balancer does not contain an instance

</div>

```
feign.FeignException$ServiceUnavailable: 
[503] Load balancer does not contain an instance for the service medical-service
```


<div dir="rtl">

**סיבות אפשריות:**

1. השירות לא רשום ב-Eureka
2. שם השירות ב-FeignClient לא תואם
3. Eureka Server לא פועל
4. Registry לא עודכן

**פתרון:**

</div>

```bash
# 1. בדוק את Eureka Dashboard
http://localhost:8761

# 2. ודא שהשמות תואמים
# application.properties של השירות:
spring.application.name=medical-service

# FeignClient:
@FeignClient(name = "medical-service")
```

<div dir="rtl">

### 12.2 בעיה: Connection Timeout

</div>

```
java.net.SocketTimeoutException: connect timed out
```

<div dir="rtl">

**פתרון:**

</div>

```properties
# הגדל את ה-timeout
spring.cloud.openfeign.client.config.default.connect-timeout=10000
spring.cloud.openfeign.client.config.default.read-timeout=30000
```

<div dir="rtl">

### 12.3 בעיה: JSON Decode Error

</div>

```
feign.codec.DecodeException: Error while extracting response
```

<div dir="rtl">

**סיבות אפשריות:**

1. DTO לא תואם לJSON
2. חסרים Getters/Setters
3. חסר NoArgsConstructor

**פתרון:**

</div>




```java
@Data                    // Lombok - מייצר Getters/Setters
@NoArgsConstructor       // חובה ל-JSON deserialization
@AllArgsConstructor      // אופציונלי - שימושי עם Builder
@Builder                 // אופציונלי
public class MedicationResponse {
    private String id;
    private String name;
    private String description;
    private double price;
}
```

<div dir="rtl">

### 12.4 בעיה: PathVariable not found

</div>

```
java.lang.IllegalStateException: PathVariable annotation was empty on param 0
```

<div dir="rtl">

**פתרון:**

</div>

```java
// שגוי - חסר שם מפורש
@GetMapping("/api/medications/{id}")
MedicationResponse get(@PathVariable String id);

// נכון - שם מפורש
@GetMapping("/api/medications/{id}")
MedicationResponse get(@PathVariable("id") String id);
```

<div dir="rtl">

### 12.5 בעיה: Non-Unique Result

</div>

```
org.hibernate.NonUniqueResultException: Query did not return a unique result: 2 results
```

<div dir="rtl">

**פתרון:**

</div>

```java
// Repository - שימוש ב-findFirst
Optional<InventoryItem> findFirstByMedicationNameIgnoreCase(String name);

// או החזרת List
List<InventoryItem> findByMedicationNameIgnoreCase(String name);
```

<div dir="rtl">

### 12.6 טבלת בעיות ופתרונות



```
+--------------------------------+------------------------------------------+
 בעיה                            פתרון                                    
+--------------------------------+------------------------------------------+
 503 Service Unavailable         בדוק רישום ב-Eureka ושם השירות           
 Connection Timeout              הגדל connect-timeout                     
 Read Timeout                    הגדל read-timeout                        
 JSON Decode Error               בדוק DTO - annotations ושדות             
 PathVariable Error              הוסף שם מפורש: @PathVariable("name")     
 No qualifying bean              בדוק @EnableFeignClients                 
 Non-Unique Result               השתמש ב-findFirst או החזר List           
 Circuit Breaker Open            בדוק את מצב השירות המרוחק                
+--------------------------------+------------------------------------------+
```



-----

## סיכום

### מה למדנו

1. **OpenFeign** - Declarative HTTP Client שמפשט קריאות בין שירותים
2. **Spring Cloud LoadBalancer** - Client-side load balancing עם Round Robin
3. **Eureka Integration** - Service Discovery אוטומטי
4. **Error Handling** - טיפול נכון בשגיאות
5. **Best Practices** - כללים לכתיבה נכונה

### נקודות חשובות לזכור

- שם השירות ב-@FeignClient חייב להתאים ל-spring.application.name
- תמיד להגדיר timeouts מתאימים
- לטפל בשגיאות במקום לתת להן להתפשט
- להשתמש ב-DTOs ייעודיים ולא ב-Entities
- לרשום לוגים ברמת DEBUG בפיתוח

</div>
