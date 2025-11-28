<div dir="rtl">

# מדריך מהיר - תקשורת בין שירותים

## קבצים שנוצרו

1. **microservices-communication-complete.md** - מסמך מקיף עם כל הקוד
2. **microservices-communication-tests.http** - בדיקות HTTP מלאות

## מה צריך להוסיף לכל שירות

### 1. Medical Service

**קבצים חדשים:**
- `config/AppConfig.java` - הגדרת RestTemplate
- עדכון `MedicationController.java` - הוספת endpoint `GET /{id}`
- עדכון `MedicationService.java` - הוספת מתודה `getMedicationById`

### 2. Inventory Service

**קבצים חדשים:**
- `config/AppConfig.java` - הגדרת RestTemplate
- עדכון `InventoryController.java` - הוספת endpoints:
  - `GET /check-availability/{medicationId}`
  - `POST /reduce-stock/{medicationId}`
- עדכון `InventoryService.java` - הוספת מתודות:
  - `isAvailable()`
  - `reduceStock()`

### 3. Appointment Service

**קבצים חדשים:**
- `config/AppConfig.java` - הגדרת RestTemplate
- `dto/MedicationResponse.java` - DTO לתקשורת עם Medical Service
- עדכון `AppointmentService.java` - הוספת מתודות:
  - `verifyMedicationExists()`
  - `checkInventoryAvailability()`
  - `reduceInventoryStock()`

## שינויים חובה

### בכל Main Application Class

</div>

```java
@SpringBootApplication
@EnableDiscoveryClient  // הוסף את זה!
public class YourServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourServiceApplication.class, args);
    }
}
```

<div dir="rtl">

### הוספת AppConfig בכל שירות

</div>

```java
package com.example.yourservice.config;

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

### תלויות Maven

וודא שיש לך ב-pom.xml:

</div>

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

<div dir="rtl">

## זרימת עבודה פשוטה

### תרחיש: קביעת תור עם תרופה

1. **Appointment Service** מקבל בקשה לתור
2. שואל את **Medical Service**: "האם התרופה קיימת?"
3. שואל את **Inventory Service**: "יש מלאי?"
4. אומר ל-**Inventory Service**: "תפחית X מהמלאי"
5. שומר את התור במסד הנתונים שלו

## נקודות חשובות

1. השתמש בשם השירות ולא ב-IP:
   - נכון: `http://medical-service/api/medications/`
   - לא נכון: `http://localhost:8081/api/medications/`

2. הוסף `@LoadBalanced` ל-RestTemplate

3. וודא ש-Eureka Server רץ לפני כל השירותים

4. כל שירות חייב להיות רשום ב-Eureka

## בדיקה מהירה

</div>

```bash
# בדוק ש-Eureka רואה את כל השירותים
curl http://localhost:8761
```

<div dir="rtl">

אמור לראות:
- MEDICAL-SERVICE
- INVENTORY-SERVICE  
- APPOINTMENT-SERVICE

## סדר הפעלה

</div>

```bash
# 1. הפעל Eureka
cd eureka-server && mvn spring-boot:run

# 2. המתן 30 שניות

# 3. הפעל Medical Service
cd medical-service && mvn spring-boot:run

# 4. הפעל Inventory Service
cd inventory-service && mvn spring-boot:run

# 5. הפעל Appointment Service
cd appointment-service && mvn spring-boot:run
```

<div dir="rtl">

## בדיקה ראשונה

</div>

```http
### 1. צור תרופה
POST http://localhost:8081/api/medications
Content-Type: application/json

{
  "name": "Test Medicine",
  "description": "Test",
  "price": 10.0
}

### 2. שמור את ה-ID שקיבלת!
### לדוגמה: 691e1ac8978b7abad1217c37

### 3. הוסף למלאי
POST http://localhost:8083/api/inventory
Content-Type: application/json

{
  "medicationId": "691e1ac8978b7abad1217c37",
  "medicationName": "Test Medicine",
  "quantity": 100,
  "minQuantity": 10,
  "expiryDate": "2025-12-31",
  "location": "Test"
}

### 4. קבע תור
POST http://localhost:8082/api/appointments
Content-Type: application/json

{
  "appointmentMedicationsDTOs": [
    {
      "medicationId": "691e1ac8978b7abad1217c37",
      "name": "Test Medicine",
      "quantity": 2
    }
  ]
}
```

<div dir="rtl">

אם עבד - הצלחת! המלאי אמור להיות עכשיו 98.

---

**לפרטים המלאים ראה את הקובץ: microservices-communication-complete.md**

</div>
