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