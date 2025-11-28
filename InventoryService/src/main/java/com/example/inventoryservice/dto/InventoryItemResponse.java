package com.example.inventoryservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InventoryItemResponse {
private Long id;
private String medicationId;
private String medicationName;
private int quantity;
private int minQuantity;
private LocalDate expiryDate;
private String location;
private LocalDateTime lastUpdated;
private boolean lowStock;
private boolean expiringSoon;
}