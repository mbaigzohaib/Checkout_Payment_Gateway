package com.checkout.payment.gateway.controller;

import com.checkout.payment.gateway.model.PaymentRequest;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/payments")
@Tag(name = "Payments", description = "Process and retrieve card payments via the acquiring bank")
public class PaymentGatewayController {

  private final PaymentGatewayService paymentGatewayService;

  public PaymentGatewayController(PaymentGatewayService paymentGatewayService) {
    this.paymentGatewayService = paymentGatewayService;
  }

  @Operation(summary = "Retrieve a previously processed payment by its id")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Payment found"),
      @ApiResponse(responseCode = "404", description = "No payment exists with the given id")
  })
  @GetMapping("/{id}")
  public ResponseEntity<PaymentResponse> getPostPaymentEventById(@PathVariable UUID id) {
    return new ResponseEntity<>(paymentGatewayService.getPaymentById(id), HttpStatus.OK);
  }

  @Operation(summary = "Process a new card payment",
      description = "Validates the request, then forwards it to the acquiring bank for authorization. "
          + "Invalid requests are rejected without ever contacting the bank.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Payment processed - status is Authorized or Declined"),
      @ApiResponse(responseCode = "400", description = "Rejected - invalid request, no bank call was made"),
      @ApiResponse(responseCode = "503", description = "The acquiring bank is currently unavailable")
  })
  @PostMapping
  public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest paymentRequest) {
    PaymentResponse response = paymentGatewayService.processPayment(paymentRequest);
    return new ResponseEntity<>(response, HttpStatus.CREATED);
  }
}
