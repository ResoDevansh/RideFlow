package com.rideflow.payment.controller;

import com.rideflow.payment.dto.PaymentResponse;
import com.rideflow.payment.service.PaymentNotFoundException;
import com.rideflow.payment.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/trip/{tripId}")
    public PaymentResponse getByTripId(@PathVariable UUID tripId) {
        return paymentService.getByTripId(tripId);
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    public ProblemDetail handleNotFound(PaymentNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}
