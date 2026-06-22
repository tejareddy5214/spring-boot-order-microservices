package com.teja.paymentservice.controller;

import com.teja.paymentservice.dto.PaymentRequest;
import com.teja.paymentservice.entity.Payment;
import com.teja.paymentservice.entity.PaymentStatus;
import com.teja.paymentservice.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;

    @Autowired
    public PaymentController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @PostMapping
    public ResponseEntity<Payment> process(@RequestBody PaymentRequest request) {
        Payment payment = new Payment();
        payment.setOrderId(request.getOrderId());
        payment.setAmount(request.getAmount());
        // Simplified simulation: any positive amount succeeds.
        payment.setStatus(request.getAmount() != null && request.getAmount() > 0
                ? PaymentStatus.SUCCESS : PaymentStatus.FAILED);
        payment.setProcessedAt(LocalDateTime.now());
        return new ResponseEntity<>(paymentRepository.save(payment), HttpStatus.CREATED);
    }

    @GetMapping("/order/{orderId}")
    public Payment getByOrderId(@PathVariable Long orderId) {
        return paymentRepository.findAll().stream()
                .filter(p -> p.getOrderId().equals(orderId))
                .findFirst()
                .orElse(null);
    }
}
