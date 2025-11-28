<div dir="rtl">

-----

# מדריך: הוספת Eureka Server נוסף כגיבוי (High Availability)

## תוכן עניינים

1. [למה צריך Eureka נוסף](#1-למה-צריך-eureka-נוסף)
2. [ארכיטקטורה לפני ואחרי](#2-ארכיטקטורה-לפני-ואחרי)
3. [הגדרת Eureka Server ראשון (קיים)](#3-הגדרת-eureka-server-ראשון)
4. [הגדרת Eureka Server שני (חדש)](#4-הגדרת-eureka-server-שני)
5. [עדכון השירותים (Clients)](#5-עדכון-השירותים)
6. [הרצה ובדיקה](#6-הרצה-ובדיקה)
7. [תרחישי כשל ושחזור](#7-תרחישי-כשל-ושחזור)

-----

## 1. למה צריך Eureka נוסף

### 1.1 הבעיה עם Eureka בודד

</div>

```
+------------------------------------------------------------------+
|                 Single Point of Failure                           |
+------------------------------------------------------------------+

המצב הנוכחי:
                    +------------------+
                    | Eureka Server    |
                    | :8761            |
                    | (נקודת כשל!)     |
                    +------------------+
                           ^
          +----------------+----------------+
          |                |                |
+---------+----+  +--------+-----+  +-------+------+
| Medical      |  | Inventory    |  | Appointment  |
| Service      |  | Service      |  | Service      |
| :8081/91/92  |  | :8083/93     |  | :8082        |
+--------------+  +--------------+  +--------------+

מה קורה אם Eureka נופל?
- שירותים חדשים לא יכולים להירשם
- שירותים קיימים לא מקבלים עדכונים
- Cache מקומי עובד זמן מוגבל
- בסופו של דבר - המערכת קורסת
```

<div dir="rtl">

### 1.2 הפתרון - Eureka Cluster

</div>

```
+------------------------------------------------------------------+
|                 High Availability Cluster                         |
+------------------------------------------------------------------+

המצב החדש:
        +------------------+     +------------------+
        | Eureka Server 1  |<--->| Eureka Server 2  |
        | :8761            |     | :8762            |
        | (Primary)        |     | (Backup)         |
        +------------------+     +------------------+
                ^                        ^
                |    +------------------+|
                |    |                  ||
+---------+----+|  +-+-------+-----+  +-++-----+------+
| Medical      ||  | Inventory    |  | Appointment  |
| Service      ||  | Service      |  | Service      |
| :8081/91/92  ||  | :8083/93     |  | :8082        |
+--------------+|  +--------------+  +--------------+
                |         |                 |
                +---------+-----------------+
                (כל שירות מחובר לשני ה-Eureka Servers)

יתרונות:
- אם Eureka 1 נופל - Eureka 2 ממשיך לעבוד
- הרישומים מסונכרנים בין השרתים (Replication)
- שירותים נרשמים בשניהם במקביל
```

<div dir="rtl">

-----

## 2. ארכיטקטורה לפני ואחרי

### 2.1 לפני - Eureka בודד

</div>

```mermaid
graph TB
    subgraph "Current Architecture"
        E1[Eureka Server<br/>localhost:8761]
        
        M1[Medical :8081]
        M2[Medical :8091]
        M3[Medical :8092]
        
        I1[Inventory :8083]
        I2[Inventory :8093]
        
        A1[Appointment :8082]
        
        M1 & M2 & M3 --> E1
        I1 & I2 --> E1
        A1 --> E1
    end
```

<div dir="rtl">

### 2.2 אחרי - Eureka Cluster

</div>

```mermaid
graph TB
    subgraph "HA Architecture"
        E1[Eureka Server 1<br/>localhost:8761]
        E2[Eureka Server 2<br/>localhost:8762]
        
        E1 <-->|Replication| E2
        
        M1[Medical :8081]
        M2[Medical :8091]
        M3[Medical :8092]
        
        I1[Inventory :8083]
        I2[Inventory :8093]
        
        A1[Appointment :8082]
        
        M1 & M2 & M3 --> E1 & E2
        I1 & I2 --> E1 & E2
        A1 --> E1 & E2
    end
```

<div dir="rtl">

-----

## 3. הגדרת Eureka Server ראשון

### 3.1 מבנה הפרויקט

</div>

```
eureka-server-1/
    +-- src/main/java/com/example/eurekaserver/
    |   +-- EurekaServer1Application.java
    +-- src/main/resources/
    |   +-- application.properties
    +-- pom.xml
```

<div dir="rtl">

### 3.2 קובץ Application

</div>

```java
package com.example.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class EurekaServer1Application {
    public static void main(String[] args) {
        SpringApplication.run(EurekaServer1Application.class, args);
    }
}
```

<div dir="rtl">

### 3.3 application.properties - Eureka Server 1 (מעודכן)

</div>

```properties
# ===== Eureka Server 1 Configuration =====

# Basic Settings
spring.application.name=eureka-server
server.port=8761

# Eureka Instance Settings
eureka.instance.hostname=localhost
eureka.instance.instance-id=eureka-server-1

# ===== CLUSTER SETTINGS (NEW) =====
# In cluster mode, each server registers with the OTHER servers

# Register with other Eureka servers (for replication)
eureka.client.register-with-eureka=true

# Fetch registry from other Eureka servers
eureka.client.fetch-registry=true

# Point to the OTHER Eureka server(s) in the cluster
# Server 1 points to Server 2
eureka.client.serviceUrl.defaultZone=http://localhost:8762/eureka/

# ===== Server Settings =====
# Disable self-preservation for development (enable in production)
eureka.server.enable-self-preservation=false

# How often to check for expired instances (ms)
eureka.server.eviction-interval-timer-in-ms=5000

# Wait time before first replication attempt
eureka.server.wait-time-in-ms-when-sync-empty=0
```

<div dir="rtl">

### 3.4 pom.xml

</div>

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.4.0</version>
        <relativePath/>
    </parent>
    
    <groupId>com.example</groupId>
    <artifactId>eureka-server</artifactId>
    <version>1.0.0</version>
    <name>eureka-server</name>
    <description>Eureka Server for Service Discovery</description>
    
    <properties>
        <java.version>21</java.version>
        <spring-cloud.version>2024.0.0</spring-cloud.version>
    </properties>
    
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-server</artifactId>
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
    
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

<div dir="rtl">

-----

## 4. הגדרת Eureka Server שני

### 4.1 אפשרות א - פרויקט נפרד

</div>

```
eureka-server-2/
    +-- src/main/java/com/example/eurekaserver/
    |   +-- EurekaServer2Application.java
    +-- src/main/resources/
    |   +-- application.properties
    +-- pom.xml
```

<div dir="rtl">

### 4.2 application.properties - Eureka Server 2

</div>

```properties
# ===== Eureka Server 2 Configuration =====

# Basic Settings
spring.application.name=eureka-server
server.port=8762

# Eureka Instance Settings
eureka.instance.hostname=localhost
eureka.instance.instance-id=eureka-server-2

# ===== CLUSTER SETTINGS =====
# Register with other Eureka servers (for replication)
eureka.client.register-with-eureka=true

# Fetch registry from other Eureka servers
eureka.client.fetch-registry=true

# Point to the OTHER Eureka server(s) in the cluster
# Server 2 points to Server 1
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/

# ===== Server Settings =====
# Disable self-preservation for development
eureka.server.enable-self-preservation=false

# How often to check for expired instances (ms)
eureka.server.eviction-interval-timer-in-ms=5000

# Wait time before first replication attempt
eureka.server.wait-time-in-ms-when-sync-empty=0
```

<div dir="rtl">

### 4.3 אפשרות ב - אותו פרויקט עם Profiles

אם רוצים להריץ משני JAR של אותו פרויקט:

**application-eureka1.properties:**

</div>

```properties
server.port=8761
eureka.instance.instance-id=eureka-server-1
eureka.client.serviceUrl.defaultZone=http://localhost:8762/eureka/
```

<div dir="rtl">

**application-eureka2.properties:**

</div>

```properties
server.port=8762
eureka.instance.instance-id=eureka-server-2
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
```

<div dir="rtl">

**הרצה:**

</div>

```bash
# Terminal 1 - Eureka Server 1
java -jar eureka-server.jar --spring.profiles.active=eureka1

# Terminal 2 - Eureka Server 2
java -jar eureka-server.jar --spring.profiles.active=eureka2
```

<div dir="rtl">

### 4.4 אפשרות ג - הרצה עם Override

</div>

```bash
# Terminal 1 - Eureka Server 1 (default port 8761)
java -jar eureka-server.jar

# Terminal 2 - Eureka Server 2
java -jar eureka-server.jar \
    --server.port=8762 \
    --eureka.instance.instance-id=eureka-server-2 \
    --eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
```

<div dir="rtl">

-----

## 5. עדכון השירותים

### 5.1 השינוי הנדרש

כל השירותים צריכים להצביע על **שני** ה-Eureka Servers.

### 5.2 Medical Service - application.properties

</div>

```properties
# ===== Medical Service Configuration =====

spring.application.name=medical-service
server.port=8081

# MongoDB
spring.data.mongodb.host=localhost
spring.data.mongodb.port=27018
spring.data.mongodb.database=medical
spring.data.mongodb.username=root
spring.data.mongodb.password=admin
spring.data.mongodb.authentication-database=admin

# ===== Eureka Client - HIGH AVAILABILITY =====
# Point to BOTH Eureka servers (comma-separated)
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/,http://localhost:8762/eureka/

eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.preferIpAddress=true
eureka.instance.instance-id=${spring.application.name}:${server.port}

# Heartbeat settings
eureka.instance.lease-renewal-interval-in-seconds=30
eureka.instance.lease-expiration-duration-in-seconds=90
```

<div dir="rtl">

### 5.3 Inventory Service - application.properties

</div>

```properties
# ===== Inventory Service Configuration =====

spring.application.name=medical-inventory-service
server.port=8083

# MySQL
spring.datasource.url=jdbc:mysql://localhost:3308/inventory_db
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# ===== Eureka Client - HIGH AVAILABILITY =====
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/,http://localhost:8762/eureka/

eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.preferIpAddress=true
eureka.instance.instance-id=${spring.application.name}:${server.port}
```

<div dir="rtl">

### 5.4 Appointment Service - application.properties

</div>

```properties
# ===== Appointment Service Configuration =====

spring.application.name=appointment-service
server.port=8082

# MySQL
spring.datasource.url=jdbc:mysql://localhost:3307/appointment_db
spring.datasource.username=root
spring.datasource.password=admin
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# ===== Eureka Client - HIGH AVAILABILITY =====
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/,http://localhost:8762/eureka/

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

## 6. הרצה ובדיקה

### 6.1 סדר הרצה

</div>

```bash
# ===== שלב 1: הרצת Eureka Servers =====

# Terminal 1 - Eureka Server 1
cd eureka-server-1
mvn spring-boot:run
# או: java -jar target/eureka-server.jar

# Terminal 2 - Eureka Server 2
cd eureka-server-2
mvn spring-boot:run --Dspring-boot.run.arguments=--server.port=8762
# או: java -jar target/eureka-server.jar --server.port=8762

# המתן עד שהשרתים מסונכרנים (10-30 שניות)

# ===== שלב 2: הרצת השירותים =====

# Terminal 3 - Medical Service (instance 1)
cd medical-service
mvn spring-boot:run

# Terminal 4 - Medical Service (instance 2)
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8091

# Terminal 5 - Medical Service (instance 3)
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8092

# Terminal 6 - Inventory Service (instance 1)
cd inventory-service
mvn spring-boot:run

# Terminal 7 - Inventory Service (instance 2)
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8093

# Terminal 8 - Appointment Service
cd appointment-service
mvn spring-boot:run
```

<div dir="rtl">

### 6.2 בדיקת Eureka Dashboards

</div>

```
+------------------------------------------------------------------+
|                    Eureka Dashboard URLs                          |
+------------------------------------------------------------------+

Eureka Server 1: http://localhost:8761
Eureka Server 2: http://localhost:8762

בשני ה-Dashboards צריך לראות:
+------------------------------------------------------------------+
| Application                | Status                               |
+------------------------------------------------------------------+
| EUREKA-SERVER             | UP (2) - eureka-server-1, eureka-server-2
| MEDICAL-SERVICE           | UP (3) - :8081, :8091, :8092         |
| MEDICAL-INVENTORY-SERVICE | UP (2) - :8083, :8093                |
| APPOINTMENT-SERVICE       | UP (1) - :8082                       |
+------------------------------------------------------------------+

חשוב: שני ה-Dashboards צריכים להציג את אותם הנתונים!
```

<div dir="rtl">

### 6.3 בדיקות HTTP

</div>

```http
### ===== בדיקת Eureka Server 1 =====

### קבלת כל השירותים הרשומים
GET http://localhost:8761/eureka/apps
Accept: application/json

### ===== בדיקת Eureka Server 2 =====

### קבלת כל השירותים הרשומים
GET http://localhost:8762/eureka/apps
Accept: application/json

### ===== בדיקת Health של כל השירותים =====

### דרך Appointment Service
GET http://localhost:8082/api/appointments/health/all

### תוצאה צפויה:
# === System Health Check ===
# Appointment Service: 8082 - OK
# Medical Service: Medical Service running on port: 8081 - OK
# Inventory Service: Inventory Service running on port: 8083 - OK

### ===== בדיקת Load Balancing =====

### הרץ מספר פעמים - אמור לקבל פורטים שונים
GET http://localhost:8082/api/appointments/test-loadbalancer

# Response 1: Medical Service running on port: 8081
# Response 2: Medical Service running on port: 8091
# Response 3: Medical Service running on port: 8092
# Response 4: Medical Service running on port: 8081 (חוזר)
```

<div dir="rtl">

-----

## 7. תרחישי כשל ושחזור

### 7.1 תרחיש: Eureka Server 1 נופל

</div>

```
+------------------------------------------------------------------+
|              Scenario: Eureka Server 1 Down                       |
+------------------------------------------------------------------+

לפני הכשל:
+------------------+     +------------------+
| Eureka 1 :8761   |<--->| Eureka 2 :8762   |
|      UP          |     |      UP          |
+------------------+     +------------------+

אחרי הכשל:
+------------------+     +------------------+
| Eureka 1 :8761   |     | Eureka 2 :8762   |
|     DOWN         |     |      UP          |
+------------------+     +------------------+

מה קורה:
1. Eureka 2 מזהה ש-Eureka 1 לא עונה
2. Eureka 2 ממשיך לשרת את כל השירותים
3. שירותים חדשים נרשמים ב-Eureka 2
4. הלקוחות (Feign) עוברים אוטומטית ל-Eureka 2

בדיקה:
- כבה את Eureka Server 1 (Ctrl+C)
- בדוק ש-http://localhost:8762 עדיין מציג את כל השירותים
- בדוק ש-health check עדיין עובד:
  GET http://localhost:8082/api/appointments/health/all
```

<div dir="rtl">

### 7.2 תרחיש: Eureka Server 1 חוזר

</div>

```
+------------------------------------------------------------------+
|              Scenario: Eureka Server 1 Recovery                   |
+------------------------------------------------------------------+

1. הפעל מחדש את Eureka Server 1
2. Eureka 1 מתחבר ל-Eureka 2
3. Eureka 2 שולח את ה-Registry המעודכן
4. Eureka 1 מסונכרן תוך שניות

בדיקה:
- הפעל את Eureka Server 1 מחדש
- המתן 10-30 שניות
- בדוק ששני ה-Dashboards מציגים אותו מידע
```

<div dir="rtl">

### 7.3 תרחיש: שני ה-Eureka Servers נופלים

</div>

```
+------------------------------------------------------------------+
|              Scenario: Both Eureka Servers Down                   |
+------------------------------------------------------------------+

מה קורה:
1. שירותים לא יכולים להירשם
2. Cache מקומי עדיין עובד (בזמן מוגבל)
3. Feign Clients ממשיכים לעבוד עם ה-Cache
4. אחרי זמן מה (ברירת מחדל: 30 שניות) - Cache מתיישן

התנהגות הלקוחות:
- eureka.client.registry-fetch-interval-seconds=30
- ה-Cache נשמר 30 שניות מהעדכון האחרון
- אחרי זה - שגיאות "No instances available"

המלצה:
- הפעל לפחות Eureka אחד בהקדם האפשרי
- שקול 3 Eureka Servers ל-Production
```

<div dir="rtl">

### 7.4 תרשים זרימה - Failover

</div>

```mermaid
sequenceDiagram
    participant AS as Appointment Service
    participant E1 as Eureka 1 :8761
    participant E2 as Eureka 2 :8762
    participant MS as Medical Service
    
    Note over AS,MS: Normal Operation
    AS->>E1: Get medical-service instances
    E1-->>AS: [8081, 8091, 8092]
    AS->>MS: HTTP Request
    
    Note over E1: Eureka 1 CRASHES
    
    AS->>E1: Get medical-service instances
    E1--xAS: Connection refused
    
    Note over AS: Failover to Eureka 2
    AS->>E2: Get medical-service instances
    E2-->>AS: [8081, 8091, 8092]
    AS->>MS: HTTP Request (continues working)
    
    Note over E1: Eureka 1 RECOVERS
    E1->>E2: Sync registry
    E2-->>E1: Full registry data
    
    Note over AS,MS: Back to Normal
    AS->>E1: Get medical-service instances
    E1-->>AS: [8081, 8091, 8092]
```

<div dir="rtl">

-----

## 8. סיכום הקבצים

### 8.1 Eureka Server 1

</div>

```
eureka-server-1/
+-- pom.xml
+-- src/main/java/com/example/eurekaserver/
|   +-- EurekaServer1Application.java
+-- src/main/resources/
    +-- application.properties
```

**application.properties:**
```properties
spring.application.name=eureka-server
server.port=8761
eureka.instance.hostname=localhost
eureka.instance.instance-id=eureka-server-1
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.serviceUrl.defaultZone=http://localhost:8762/eureka/
eureka.server.enable-self-preservation=false
```

<div dir="rtl">

### 8.2 Eureka Server 2

</div>

```
eureka-server-2/
+-- pom.xml
+-- src/main/java/com/example/eurekaserver/
|   +-- EurekaServer2Application.java
+-- src/main/resources/
    +-- application.properties
```

**application.properties:**
```properties
spring.application.name=eureka-server
server.port=8762
eureka.instance.hostname=localhost
eureka.instance.instance-id=eureka-server-2
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.server.enable-self-preservation=false
```

<div dir="rtl">

### 8.3 שינוי בכל Client

</div>

```properties
# השינוי היחיד - הוספת Eureka Server שני לרשימה
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/,http://localhost:8762/eureka/
```

<div dir="rtl">

-----

## 9. טבלת פורטים - המצב החדש

</div>

```
+------------------------------------------------------------------+
|                    Port Mapping - HA Setup                        |
+------------------------------------------------------------------+
| Service                    | Port(s)           | Notes            |
+------------------------------------------------------------------+
| Eureka Server 1            | 8761              | Primary          |
| Eureka Server 2            | 8762              | Backup           |
+------------------------------------------------------------------+
| Medical Service            | 8081, 8091, 8092  | 3 instances      |
| Inventory Service          | 8083, 8093        | 2 instances      |
| Appointment Service        | 8082              | 1 instance       |
+------------------------------------------------------------------+
| MongoDB                    | 27018             | Medical DB       |
| MySQL (Appointment)        | 3307              | Appointment DB   |
| MySQL (Inventory)          | 3308              | Inventory DB     |
+------------------------------------------------------------------+
```

<div dir="rtl">

-----

## 10. Best Practices

### 10.1 Production Recommendations

</div>

```
+------------------------------------------------------------------+
|                    Production Best Practices                      |
+------------------------------------------------------------------+

1. מספר Eureka Servers:
   - Development: 1-2
   - Staging: 2
   - Production: 3 (מומלץ)

2. Self-Preservation:
   - Development: false (לזיהוי מהיר של בעיות)
   - Production: true (ברירת מחדל)

3. Network:
   - Eureka Servers צריכים להיות ב-Network מהיר ויציב
   - שקול Availability Zones שונים

4. Health Checks:
   - הוסף Actuator health endpoints
   - Monitor את ה-Eureka Servers

5. Timeouts:
   - התאם את ה-timeouts לסביבה
   - lease-renewal-interval: 30s (default)
   - lease-expiration-duration: 90s (default)
```

<div dir="rtl">

-----

## 11. פקודות מהירות

</div>

```bash
# ===== הרצה מהירה של כל המערכת =====

# 1. Databases
docker start mongodb_medical mysql_appointment mysql_inventory

# 2. Eureka Servers
# Terminal 1:
java -jar eureka-server.jar --server.port=8761

# Terminal 2:
java -jar eureka-server.jar --server.port=8762 \
    --eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/

# 3. Services
java -jar medical-service.jar
java -jar medical-service.jar --server.port=8091
java -jar medical-service.jar --server.port=8092
java -jar inventory-service.jar
java -jar inventory-service.jar --server.port=8093
java -jar appointment-service.jar

# ===== בדיקה מהירה =====
curl http://localhost:8761/eureka/apps | jq .
curl http://localhost:8762/eureka/apps | jq .
curl http://localhost:8082/api/appointments/health/all
```

</div>
