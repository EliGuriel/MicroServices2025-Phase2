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