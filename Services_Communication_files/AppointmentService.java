package com.example.appointmentservice.service;

import com.example.appointmentservice.dto.AppointmentRequest;
import com.example.appointmentservice.entity.Appointment;
import com.example.appointmentservice.entity.AppointmentMedications;
import com.example.appointmentservice.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;

import java.util.ArrayList;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class AppointmentService {
    
    private final AppointmentRepository appointmentRepository;
    private final RestTemplate restTemplate;

    public void placeAppointment(AppointmentRequest request) {
        // שלב 1: וידוא זמינות תור (לוגיקה פנימית)
        // אם התאריך תפוס או הרופא אינו זמין, יש לזרוק שגיאה כאן.
        // verifySlotAvailability(request.getAppointmentDate()); 

        Appointment appointment = new Appointment();
        appointment.setMedicationsList(new ArrayList<>());
        appointment.setAppointmentDate(new Date()); // או התאריך מהבקשה

        // מעבר על התרופות במרשם
        request.getAppointmentMedicationsDTOs().forEach(dto -> {
            
            // שלב 2: בדיקה מול Medical Service - האם התרופה קיימת בכלל?
            String medicalUrl = "http://medical-service/api/medications/" + dto.getMedicationId();
            try {
                // ניסיון לשלוף את התרופה. אם יחזור 404, תיזרק שגיאה.
                restTemplate.getForObject(medicalUrl, Object.class); 
            } catch (HttpClientErrorException.NotFound e) {
                throw new RuntimeException("ERROR: Medication ID " + dto.getMedicationId() + " does not exist in Medical Catalog!");
            } catch (Exception e) {
                // אם השגיאה היא לא 404, אז יש בעיה בתקשורת או שהשירות לא עובד
                System.err.println("Warning: Could not verify medication from Medical Service: " + e.getMessage());
                // ניתן להחליט אם להמשיך או לזרוק שגיאה
            }

            // שלב 3: בדיקה ועדכון מול Inventory Service - הפחתת מלאי
            String inventoryUrl = "http://inventory-service/api/inventory/reduce-stock/" 
                                  + dto.getMedicationId() + "?quantity=" + dto.getQuantity();
            try {
                restTemplate.postForEntity(inventoryUrl, null, Void.class);
            } catch (Exception e) {
                throw new RuntimeException("ERROR: Insufficient stock for medication: " + dto.getName() + ". " + e.getMessage());
            }

            // הכנת הנתונים לשמירה
            AppointmentMedications item = AppointmentMedications.builder()
                    .medicationId(dto.getMedicationId())
                    .name(dto.getName())
                    .quantity(dto.getQuantity())
                    .appointment(appointment)
                    .build();
            
            appointment.getMedicationsList().add(item);
        });
        
        // שלב 4: שמירת התור והמרשם ב-DB
        appointmentRepository.save(appointment);
    }
}
