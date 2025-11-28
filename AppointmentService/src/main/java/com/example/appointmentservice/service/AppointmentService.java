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