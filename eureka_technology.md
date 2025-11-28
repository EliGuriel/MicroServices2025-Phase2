<div dir="rtl">

# מדריך מקיף: Netflix Eureka Service Discovery בסביבת Spring Boot

## תוכן עניינים

1. מבוא: הצורך ב-Service Discovery
2. ארכיטקטורת Eureka
3. הקמת Eureka Server (צד השרת)
4. הקמת Eureka Client (צד הלקוח)
5. מנגנונים מתקדמים (Self Preservation, Heartbeats)
6. שרידות ויתירות (High Availability)
7. צריכת שירותים (Load Balancing)
8. ממשק ה-REST של Eureka
9. פתרון תקלות נפוצות

-----

## 1\. מבוא: הצורך ב-Service Discovery

בארכיטקטורת מונולית (Monolith), השירותים מתקשרים ביניהם בתוך אותו מרחב זיכרון או דרך כתובות IP סטטיות וקבועות.
במעבר לארכיטקטורת Microservices בענן, המצב משתנה דרמטית:

* שירותים עולים ויורדים באופן דינמי (Scaling).
* כתובות IP ופורטים משתנים בכל הפעלה מחדש (במיוחד בסביבת Docker/Kubernetes).
* קשה לתחזק קובץ קונפיגורציה סטטי המכיל את הכתובות של כל השירותים.

**הפתרון: Service Discovery**
שרת מרכזי המשמש כ"ספר טלפונים" דינמי. כל שירות שעולה מדווח על מיקומו, וכל שירות שצריך לתקשר עם אחרים בודק בספר הטלפונים
היכן הם נמצאים.

**Netflix Eureka** הוא פתרון Client-Side Service Discovery, שבו הלקוח אחראי לשאול את השרת היכן נמצא היעד.

-----

## 2\. ארכיטקטורת Eureka

המערכת מורכבת משני חלקים עיקריים:

1. **Eureka Server:** שרת הרישום (Registry).
2. **Eureka Client:** המיקרוסרוויסים שנרשמים ומבצעים שאילתות.

<!-- end list -->

```mermaid
graph TB
    subgraph "Infrastructure"
        Server[Eureka Server<br/>Registry Holder]
    end

    subgraph "Service A Instances"
        ClientA1[Service A - Node 1]
        ClientA2[Service A - Node 2]
    end

    subgraph "Service B"
        ClientB[Service B<br/> Consumer]
    end

    ClientA1 -- 1 . Register --> Server
    ClientA2 -- 1 . Register --> Server
    ClientA1 -- 2 . Heartbeat 30s --> Server
    ClientB -- 3 . Fetch Registry --> Server
    ClientB -- 4 . Remote Call --> ClientA1
```

**תהליך החיים של שירות:**

1. **Register:** כשהשירות עולה, הוא שולח בקשת רישום לשרת עם ה-Metadata שלו (IP, Port, Service Name).
2. **Renew (Heartbeat):** השירות שולח אות חיים כל 30 שניות (ברירת מחדל) כדי למנוע הסרה מהרישום.
3. **Fetch Registry:** הלקוח מוריד עותק של הרישום למקרה שהשרת ייפול (Caching).
4. **Cancel:** כשהשירות נסגר בצורה מסודרת, הוא שולח בקשת מחיקה.

-----

## 3\. הקמת Eureka Server (צד השרת)

שרת ה-Eureka הוא אפליקציית Spring Boot עצמאית.

### תלויות Maven (pom.xml)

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

### המחלקה הראשית

יש להוסיף את האנוטציה `@EnableEurekaServer`.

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

### הגדרות (application.properties) - מצב Standalone

בסביבת פיתוח, בדרך כלל מריצים שרת בודד. יש למנוע ממנו לנסות להירשם אצל עצמו כדי למנוע שגיאות ב-Log.

</div>

```properties
server.port=8761
spring.application.name=eureka-server
# אל תירשם כלקוח אצל עצמך
eureka.client.register-with-eureka=false
# אל תנסה להוריד את ה-Registry מאחרים
eureka.client.fetch-registry=false
```

-----

<div dir="rtl">

## 4\. הקמת Eureka Client (צד הלקוח)

כל מיקרוסרוויס (למשל: `medical-service`) שרוצה להיות חלק מהמערכת.

### תלויות Maven (pom.xml)

</div>

```xml

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

<div dir="rtl">

### המחלקה הראשית

בגרסאות חדשות של Spring Cloud, האנוטציה `@EnableDiscoveryClient` היא אופציונלית כל עוד התלות קיימת ב-CLASSPATH, אך מומלץ
להוסיפה לבהירות.

</div>

```java

@SpringBootApplication
@EnableDiscoveryClient
public class MedicalServiceApplication {
}
```

<div dir="rtl">

### הגדרות (application.properties)

</div>

```properties
spring.application.name=medical-service
server.port=8081
# כתובת שרת ה-Eureka
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
# העדפה לשימוש ב-IP במקום Hostname (מומלץ בסביבת Docker)
eureka.instance.prefer-ip-address=true
# מזהה ייחודי למופע (חשוב כשיש מספר מופעים על אותה מכונה)
eureka.instance.instance-id=${spring.application.name}:${random.value}
```

-----

<div dir="rtl">

## 5\. מנגנונים מתקדמים

### Self Preservation Mode (מצב שימור עצמי)

זהו מנגנון הגנה של Eureka.
**הבעיה:** אם יש בעיית רשת זמנית, שרת ה-Eureka עלול לא לקבל Heartbeats מהרבה שירותים בו-זמנית.
**ההתנהגות הרגילה:** מחיקת השירותים מהרישום.
**במצב Self Preservation:** אם השרת מזהה ירידה דרסטית בכמות ה-Heartbeats (מתחת ל-85% ב-15 דקות), הוא מניח שהבעיה היא
ברשת ולא בשירותים עצמם. לכן, הוא **מפסיק למחוק שירותים** מהרישום עד שהמצב מתייצב.

**קונפיגורציה (בשרת):**

</div>

```properties
# ביטול המנגנון (מומלץ רק בפיתוח!)
eureka.server.enable-self-preservation=false
```

<div dir="rtl">

### Health Checks

כברירת מחדל, Eureka מסתמך על Heartbeat כדי לדעת שהשירות חי. אך השירות יכול להיות "חי" (תהליך Java רץ) אך לא מתפקד (DB
נפל).
ניתן לחבר את Eureka ל-Spring Boot Actuator כדי לדווח על סטטוס רפואי אמיתי.

**בלקוח (Client):**

</div>

```properties
eureka.client.healthcheck.enabled=true
```

<div dir="rtl">

-----

## 6\. שרידות ויתירות (High Availability)

בסביבת ייצור (Production), לא נסתמך על שרת Eureka בודד. נקים אשכול (Cluster) של שרתים שמסתנכרנים ביניהם (Peer
Awareness).

**ארכיטקטורה:**
שרת 1 רושם את שרת 2 כ-Service Url שלו, ושרת 2 רושם את שרת 1.

**הגדרות שרת 1 (Peer1):**

</div>

```properties
server.port=8761
eureka.instance.hostname=peer1
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.serviceUrl.defaultZone=http://peer2:8762/eureka/
```

<div dir="rtl">

**הגדרות שרת 2 (Peer2):**

</div>

```properties
server.port=8762
eureka.instance.hostname=peer2
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.serviceUrl.defaultZone=http://peer1:8761/eureka/
```

<div dir="rtl">

כך, המידע משוכפל בין השרתים, והלקוחות יכולים לקבל כתובת של כל אחד מהם.

-----

## 7\. צריכת שירותים (Client-Side Load Balancing)

כאשר שירות א' רוצה לפנות לשירות ב', הוא לא פונה לכתובת IP ספציפית, אלא לשם השירות (`medical-service`).
Spring Cloud משתמש ב-Spring Cloud LoadBalancer (המחליף של Ribbon) כדי:

1. לתשאל את Eureka ולקבל רשימה של כל כתובות ה-IP של `medical-service`.
2. לבחור כתובת אחת (בד"כ בשיטת Round Robin).
3. לבצע את הקריאה.

**מימוש עם RestTemplate:**

</div>

```java

@Configuration
public class Config {
    @Bean
    @LoadBalanced // חובה! מפעיל את המיירט שמחליף שם ב-IP
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}

// שימוש:
String url = "http://medical-service/api/info"; // שימוש בשם השירות
String result = restTemplate.getForObject(url, String.class);
```

<div dir="rtl">

-----

## 8\. ממשק ה-REST של Eureka

ל-Eureka יש ממשק API שמאפשר לתשאל אותו ידנית (שימושי לדיבוג וניטור).

| פעולה                  | מתודה  | URL                                   | תיאור                                 |
|:-----------------------|:-------|:--------------------------------------|:--------------------------------------|
| קבלת כל האפליקציות     | GET    | `/eureka/apps`                        | מחזיר XML/JSON עם כל השירותים הרשומים |
| קבלת פרטי שירות ספציפי | GET    | `/eureka/apps/{APP_ID}`               | פרטים על כל המופעים של שירות מסוים    |
| קבלת מופע ספציפי       | GET    | `/eureka/apps/{APP_ID}/{INSTANCE_ID}` | פרטים על מופע ספציפי                  |
| מחיקת שירות (ידנית)    | DELETE | `/eureka/apps/{APP_ID}/{INSTANCE_ID}` | מסיר שירות מהרישום בכוח               |

**דוגמה לשימוש ב-CURL:**

</div>

```bash
curl -H "Accept: application/json" http://localhost:8761/eureka/apps
```

-----

<div dir="rtl">

## 9\. פתרון תקלות נפוצות

### תקלה 1: EMERGENCY\! EUREKA MAY BE INCORRECTLY CLAIMING INSTANCES ARE UP WHEN THEY'RE NOT.

**סיבה:** מצב Self Preservation הופעל. השרת לא קיבל Heartbeats בזמן האחרון אך לא מוחק את השירותים.
**פתרון:** בסביבת פיתוח, ניתן לכבות זאת (`enable-self-preservation=false`). בייצור, יש לבדוק בעיות רשת בין הלקוחות לשרת.

### תקלה 2: Connection Refused לשירותים אחרים

**סיבה:** השירות נרשם עם `localhost` או שם מחשב פנימי, אך רץ בתוך Docker Container שבו `localhost` מתייחס לקונטיינר
עצמו.
**פתרון:** וודא שימוש ב-`prefer-ip-address=true` ושכתובות ה-IP נגישות ברשת הווירטואלית של Docker.

### תקלה 3: שירות לוקח זמן רב עד שהוא מתגלה (Delay)

**סיבה:** ישנם מספר Cache-ים בדרך:

1. בלקוח (שולח Heartbeat כל 30 שניות).
2. בשרת (Response Cache שמתעדכן כל 30 שניות).
3. בלקוח הצורך (Local Registry Fetch כל 30 שניות).
   **פתרון:** בסביבת פיתוח ניתן להקטין את הפרמטרים:

</div>

```properties
# בשרת
eureka.server.response-cache-update-interval-ms=2000
# בלקוח
eureka.client.registry-fetch-interval-seconds=5
eureka.instance.lease-renewal-interval-in-seconds=5
```

<div dir="rtl">

להלן הרחבה משמעותית ומעמיקה של המדריך, המתמקדת ב-Client-Side Load Balancing, כוונון ביצועים (Performance Tuning),
והגדרות מתקדמות (Advanced Configuration) הן בצד השרת והן בצד הלקוח.

מדריך מתקדם: Eureka ו-Load Balancing ב-Spring Boot
תוכן עניינים
תפיסת Client-Side Load Balancing

יישום Load Balancing (RestTemplate, WebClient, Feign)

אסטרטגיות איזון עומסים (Algorithms)

הגדרות מתקדמות: Eureka Server (שרת)

הגדרות מתקדמות: Eureka Client (לקוח)

אזורי זמינות (Zones & Regions)

תהליך ה-Eviction (ניקוי שירותים מתים)

1. תפיסת Client-Side Load Balancing
   בארכיטקטורה מסורתית, איזון העומסים מתבצע בצד השרת (Server-Side LB) באמצעות רכיב חומרה או תוכנה (כמו Nginx או F5)
   שנמצא לפני השרתים. ב-Microservices עם Eureka, אנו עוברים ל-Client-Side Load Balancing.

איך זה עובד?

Eureka לא מנתב את התעבורה. הוא רק מספק את המידע.

הלקוח (Service A) שואל את Eureka: "מי הם כל המופעים של Service B?"

Eureka מחזיר רשימה: [192.168.1.10:8080, 192.168.1.11:8080, 192.168.1.12:8080].

הלקוח (באמצעות Spring Cloud LoadBalancer) בוחר אלגוריתמית כתובת אחת מהרשימה ופונה אליה ישירות.

```mermaid
graph TB
subgraph "Service A (Consumer)"
LB[Load Balancer<br/>Inside Client]
App[Business Logic]
App --> LB
end

    subgraph "Service Registry"
        Eureka[Eureka Server]
    end
    
    subgraph "Service B Instances"
        B1[Instance 1]
        B2[Instance 2]
        B3[Instance 3]
    end

    LB -- 1. Get List --> Eureka
    Eureka -- 2. Return List IP1, IP2, IP3 --> LB
    LB -- 3. Choose IP2 Round Robin --> B2
    
```

1. יישום Load Balancing
   ב-Spring Cloud המודרני (גרסאות 2020.0.0 ומעלה), הספרייה Netflix Ribbon הוסרה והוחלפה ב-Spring Cloud LoadBalancer.

אפשרות א': שימוש ב-RestTemplate
כדי להפוך RestTemplate ל-Load Balancer חכם, יש להוסיף אנוטציה אחת בלבד.

קונפיגורציה:

</div>


```Java

@Configuration
public class RestTemplateConfig {

    @Bean
    @LoadBalanced // הופך את ה-Template לבעל יכולת פענוח שמות שירותים
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

<div dir="rtl">

שימוש:

במקום כתובת IP, משתמשים ב-Service ID (אותיות רישיות/קטנות לא משנות בד"כ, אך מומלץ להיצמד לשם ב-Eureka)
String url = "http://INVENTORY-SERVICE/api/stock";
String response = restTemplate.getForObject(url, String.class);
אפשרות ב': שימוש ב-WebClient (Reactive)
אם עובדים עם Spring WebFlux (ריאקטיבי), משתמשים ב-WebClient.Builder.

</div>

```Java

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

אפשרות ג': שימוש ב-OpenFeign (המומלצת ביותר)
Feign הוא לקוח דקלרטיבי שמסתיר את ה-HTTP ואת ה-Load Balancing מאחורי Interface. הוא משתמש ב-Spring Cloud LoadBalancer
באופן אוטומטי אם הוא משולב עם Eureka.

תלות (pom.xml):

</div>

```XML

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```

<div dir="rtl">

הגדרת הממשק:

</div>

```Java

@FeignClient(name = "inventory-service") // השם ב-Eureka
public interface InventoryClient {

    @GetMapping("/api/stock/{id}")
    InventoryResponse checkStock(@PathVariable("id") String productId);
}
```

<div dir="rtl">

במקרה זה, Feign יבצע אוטומטית Round Robin בין כל המופעים של inventory-service.

3. אסטרטגיות איזון עומסים (Load Balancer Algorithms)
   כברירת מחדל, Spring Cloud LoadBalancer משתמש בשיטת Round Robin (סבב מעגלי). ניתן לשנות זאת ל-Random או לכתוב אלגוריתם
   מותאם אישית.

שינוי ל-Random (אקראי)
יש להגדיר Bean מסוג ReactorLoadBalancer.

</div>

```Java

public class CustomLoadBalancerConfiguration {

    @Bean
    ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(Environment environment,
                                                            LoadBalancerClientFactory loadBalancerClientFactory) {
        String name = environment.getProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        return new RandomLoadBalancer(loadBalancerClientFactory
                .getLazyProvider(name, ServiceInstanceListSupplier.class),
                name);
    }
}
```

<div dir="rtl">

ואז לקשר את הקונפיגורציה ללקוח הספציפי:

</div>

```Java

@Configuration
@LoadBalancerClient(name = "inventory-service", configuration = CustomLoadBalancerConfiguration.class)
public class MyConfig {
}
```

<div dir="rtl">

4. הגדרות מתקדמות: Eureka Server (שרת)
   שרת ה-Eureka הוא קריטי ליציבות. להלן הגדרות לכוונון ביצועים וזיהוי תקלות.

ניהול Self Preservation (שימור עצמי)
מנגנון שמונע מ-Eureka למחוק שירותים אם הוא חושד שיש בעיית רשת רחבה (ולא נפילה של שירות ספציפי).

</div>

```Properties

# הפעלה/כיבוי (True בייצור, False בפיתוח)
eureka.server.enable-self-preservation=true
# הסף באחוזים להפעלת המצב. אם פחות מ-85% מה-Heartbeats הצפויים מגיעים, המצב מופעל.
eureka.server.renewal-percent-threshold=0.85
```

<div dir="rtl">

ניהול Cache (זמני תגובה)
Eureka משתמשת ב-Response Cache כדי לא לפנות למסד הנתונים הפנימי בכל בקשה. זה משפר ביצועים אך יוצר השהייה (Latency)
בגילוי שירותים חדשים.

</div>

```Properties

# כל כמה זמן השרת מעדכן את ה-Cache שלו ללקוחות (ברירת מחדל: 30 שניות)
# בפיתוח מומלץ להוריד ל-2-3 שניות כדי לראות שינויים מהר. בייצור: להשאיר 30.
eureka.server.response-cache-update-interval-ms=3000
# זמן ההמתנה לפני מחיקת שירות שלא שלח Heartbeat (ברירת מחדל: 90 שניות)
eureka.instance.lease-expiration-duration-in-seconds=90
```

<div dir="rtl">

ניהול Eviction (ניקוי)
תהליך שרץ ברקע ומוחק שירותים שפג תוקפם.

</div>

```Properties

# כל כמה זמן ירוץ התהליך שבודק שירותים מתים (ברירת מחדל: 60 שניות)
eureka.server.eviction-interval-timer-in-ms=60000
```

<div dir="rtl">

5. הגדרות מתקדמות: Eureka Client (לקוח)
   הלקוח אחראי על שני דברים: לשלוח דופק (Heartbeat) ולרענן את רשימת השירותים (Fetch Registry).

כוונון זמנים (Latency Tuning)
בסביבת ייצור, לוקח לשירות חדש עד כ-90 שניות להיות גלוי לכולם בגלל הקאשים השונים. ניתן לקצר זאת.

</div>

```Properties

# כל כמה זמן הלקוח שולח Heartbeat לשרת (ברירת מחדל: 30 שניות)
eureka.instance.lease-renewal-interval-in-seconds=30
# כל כמה זמן הלקוח מושך עדכונים מהשרת (ברירת מחדל: 30 שניות)
eureka.client.registry-fetch-interval-seconds=30
```

<div dir="rtl">

הערה: קיצור זמנים אלו מגדיל את העומס ברשת ובשרת ה-Eureka.

שליחת Metadata מותאם אישית
ניתן לשלוח מידע נוסף על השירות (כגון גרסה, אזור, או תגיות) שיעזור בניתוב חכם יותר.

</div>

```Properties

# הוספת מידע למטא-דאטה
eureka.instance.metadata-map.version=v1
eureka.instance.metadata-map.region=us-east-1
eureka.instance.metadata-map.environment=production
```

<div dir="rtl">

ה-Load Balancer בצד הלקוח יכול להשתמש במידע זה (למשל: "תמיד תעדיף שירות עם גרסה v1").

Health Check מתקדם
כברירת מחדל, הסטטוס ב-Eureka הוא UP כל עוד התהליך רץ. מומלץ לחבר זאת ל-Spring Boot Actuator כדי שהסטטוס ישקף את מצב ה-DB
או תלויות אחרות.

</div>

```Properties

# מאפשר ל-Eureka לקרוא את הסטטוס האמיתי מ-Actuator (/actuator/health)
eureka.client.healthcheck.enabled=true
```

<div dir="rtl">

6. אזורי זמינות (Zones & Regions)
   עבור מערכות גדולות (במיוחד ב-AWS), Eureka תומכת בחלוקה לאזורים כדי להקטין Latency ולחסוך עלויות תעבורה. המטרה: שירות
   באזור us-east-1a יעדיף לדבר עם שירות אחר שנמצא באותו אזור us-east-1a.

הגדרה בלקוח:

</div>

```Properties

# הגדרת האזור אליו משתייך השירות
eureka.instance.metadata-map.zone=us-east-1a
# העדפה לאזור הנוכחי (ברירת מחדל: true)
eureka.client.prefer-same-zone-eureka=true
```

<div dir="rtl">

אם Spring Cloud LoadBalancer מזהה שהמופע רץ באותו Zone, הוא ייתן לו עדיפות על פני מופעים ב-Zones אחרים.

7. תהליך ה-Eviction (ניקוי שירותים מתים) - סיכום ויזואלי
   הבנת תהליך הסרת שירות מת היא קריטית לפתרון תקלות.

קטע קוד

</div>

```mermaid
sequenceDiagram
    participant Service as Failed Service
    participant Eureka as Eureka Server
    participant Client as Other Client
    Note over Service: Service Crashes (No Shutdown Hook)

    loop Every 30s
        Eureka ->> Eureka: Check Heartbeats
    end

    Note over Eureka: 90s passed since last heartbeat
    Eureka ->> Eureka: Eviction Task Runs (60s interval)
    Note over Eureka: Identify Expired Lease
    Eureka ->> Eureka: Remove Service from Registry
    Client ->> Eureka: Fetch Registry (30s interval)
    Eureka -->> Client: Updated List (Service Removed)
    Note over Client: Client stops calling failed service
```

<div dir="rtl">

Lease Expiration: השירות לא שלח Heartbeat במשך 90 שניות.

Eviction Task: תהליך הניקוי בשרת רץ (כל 60 שניות) ומוחק את הרשומה.

Client Fetch: הלקוחות האחרים מושכים את הרשימה המעודכנת (כל 30 שניות).

סך הכל: יכול לקחת בין 2 ל-3 דקות עד ששירות שקרס נעלם לחלוטין מהמערכת בקונפיגורציה הדיפולטיבית.

</div>
