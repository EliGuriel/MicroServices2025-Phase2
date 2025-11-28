package com.example.medicalservice.dto;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MedicationResponse {
    private String id;
    private String name;
    private String description;
    private double price;
}