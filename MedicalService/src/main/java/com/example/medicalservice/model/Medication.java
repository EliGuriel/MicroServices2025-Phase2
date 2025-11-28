package com.example.medicalservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "medications")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Medication {
    @Id
    private String id;
    private String name;
    private String description;
    private double price;
    private boolean available;  // שדה חדש - האם התרופה זמינה
}