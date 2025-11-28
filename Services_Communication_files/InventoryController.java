package com.example.inventoryservice.controller;
import com.example.inventoryservice.dto.InventoryItemRequest;
import com.example.inventoryservice.dto.InventoryItemResponse;
import com.example.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {
    
    private final InventoryService inventoryService;
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void addInventoryItem(@RequestBody InventoryItemRequest request) {
        inventoryService.addInventoryItem(request);
    }
    
    @GetMapping("/{id}")
    public InventoryItemResponse getInventoryItem(@PathVariable Long id) {
        return inventoryService.getInventoryItem(id);
    }
    
    @GetMapping("/check-availability/{medicationId}")
    public boolean checkAvailability(@PathVariable String medicationId, @RequestParam int quantity) {
        return inventoryService.isAvailable(medicationId, quantity);
    }
    
    @PostMapping("/reduce-stock/{medicationId}")
    public void reduceStock(@PathVariable String medicationId, @RequestParam int quantity) {
        inventoryService.reduceStock(medicationId, quantity);
    }
}
