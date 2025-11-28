package com.example.medicalservice.dto;
import lombok.Data;

@Data
public class MedicationRequest {
    private String name;
    private String description;
    private double price;
}