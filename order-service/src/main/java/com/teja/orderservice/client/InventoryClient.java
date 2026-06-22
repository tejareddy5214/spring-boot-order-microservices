package com.teja.orderservice.client;

import com.teja.orderservice.dto.StockUpdateRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @GetMapping("/api/inventory/{productId}/in-stock")
    boolean isInStock(@PathVariable("productId") Long productId, @RequestParam("quantity") Integer quantity);

    @PutMapping("/api/inventory/{productId}/reduce")
    void reduceStock(@PathVariable("productId") Long productId, @RequestBody StockUpdateRequest request);
}
