package com.example.medicalservice.repository;

import com.example.medicalservice.model.Medication;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MedicationRepository extends MongoRepository<Medication, String> {
    
    // מציאת תרופות זמינות בלבד
    List<Medication> findByAvailableTrue();
    
    // מציאת תרופה לפי שם
    Optional<Medication> findByName(String name);
    
    // מציאת תרופות לפי שם חלקי (חיפוש)
    List<Medication> findByNameContainingIgnoreCase(String name);
}