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