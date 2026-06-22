package com.teja.inventoryservice.controller;

import com.teja.inventoryservice.dto.StockUpdateRequest;
import com.teja.inventoryservice.entity.Inventory;
import com.teja.inventoryservice.repository.InventoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryRepository inventoryRepository;

    @Autowired
    public InventoryController(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @PostMapping
    public ResponseEntity<Inventory> create(@RequestBody Inventory inventory) {
        return new ResponseEntity<>(inventoryRepository.save(inventory), HttpStatus.CREATED);
    }

    @GetMapping("/{productId}")
    public Inventory getByProductId(@PathVariable Long productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No inventory record for product: " + productId));
    }

    @GetMapping("/{productId}/in-stock")
    public boolean isInStock(@PathVariable Long productId, @RequestParam(defaultValue = "1") Integer quantity) {
        return inventoryRepository.findByProductId(productId)
                .map(inv -> inv.getQuantity() >= quantity)
                .orElse(false);
    }

    @PutMapping("/{productId}/reduce")
    public ResponseEntity<Inventory> reduceStock(@PathVariable Long productId,
                                                  @RequestBody StockUpdateRequest request) {
        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No inventory record for product: " + productId));
        if (inventory.getQuantity() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient stock for product: " + productId);
        }
        inventory.setQuantity(inventory.getQuantity() - request.getQuantity());
        return ResponseEntity.ok(inventoryRepository.save(inventory));
    }
}
