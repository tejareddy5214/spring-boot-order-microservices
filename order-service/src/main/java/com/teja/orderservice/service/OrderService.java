package com.teja.orderservice.service;

import com.teja.orderservice.client.InventoryClient;
import com.teja.orderservice.client.PaymentClient;
import com.teja.orderservice.client.ProductClient;
import com.teja.orderservice.dto.*;
import com.teja.orderservice.entity.Order;
import com.teja.orderservice.entity.OrderStatus;
import com.teja.orderservice.exception.OrderProcessingException;
import com.teja.orderservice.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Orchestrates the order workflow across product, inventory, and payment
 * services using Feign clients. This demonstrates a simple choreography of
 * synchronous inter-service calls in a microservices architecture.
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;

    @Autowired
    public OrderService(OrderRepository orderRepository, ProductClient productClient,
                         InventoryClient inventoryClient, PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
    }

    public Order placeOrder(OrderRequest request) {
        ProductDto product = productClient.getProduct(request.getProductId());
        if (product == null) {
            throw new OrderProcessingException("Product not found: " + request.getProductId());
        }

        boolean inStock = inventoryClient.isInStock(request.getProductId(), request.getQuantity());
        if (!inStock) {
            throw new OrderProcessingException("Insufficient stock for product: " + request.getProductId());
        }

        double totalAmount = product.getPrice() * request.getQuantity();

        Order order = new Order();
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatus.CREATED);
        order.setCreatedAt(LocalDateTime.now());
        order = orderRepository.save(order);

        inventoryClient.reduceStock(request.getProductId(), new StockUpdateRequest(request.getQuantity()));

        PaymentResponse payment = paymentClient.processPayment(new PaymentRequest(order.getId(), totalAmount));

        order.setStatus("SUCCESS".equals(payment.getStatus()) ? OrderStatus.CONFIRMED : OrderStatus.FAILED);
        return orderRepository.save(order);
    }

    public Order getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderProcessingException("Order not found: " + id));
    }
}
