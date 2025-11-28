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