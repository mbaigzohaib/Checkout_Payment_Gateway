package com.checkout.payment.gateway.exception;

import com.checkout.payment.gateway.model.ErrorResponse;
import com.checkout.payment.gateway.model.RejectedPaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.http.converter.HttpMessageNotReadableException;
import java.util.List;

@ControllerAdvice
public class CommonExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(CommonExceptionHandler.class);

  @ExceptionHandler(RecordNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleException(RecordNotFoundException ex) {
    LOG.error("Exception happened", ex);
    return new ResponseEntity<>(new ErrorResponse("Page not found"),
        HttpStatus.NOT_FOUND);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<RejectedPaymentResponse> handleValidationException(MethodArgumentNotValidException ex) {
    List<String> errors = ex.getBindingResult().getFieldErrors().stream()
        .map(FieldError::getDefaultMessage)
        .toList();

    LOG.warn("Payment rejected due to validation errors: {}", errors);

    return new ResponseEntity<>(new RejectedPaymentResponse(errors), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(AcquiringBankUnavailableException.class)
  public ResponseEntity<ErrorResponse> handleAcquiringBankUnavailable(AcquiringBankUnavailableException ex) {
    LOG.error("Acquiring bank unavailable", ex);
    return new ResponseEntity<>(new ErrorResponse("Acquiring bank is currently unavailable"), HttpStatus.SERVICE_UNAVAILABLE);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<RejectedPaymentResponse> handleMalformedJson(HttpMessageNotReadableException ex) {
    LOG.warn("Payment rejected due to malformed request body", ex);
    return new ResponseEntity<>(
        new RejectedPaymentResponse(List.of("Request body is malformed or contains an invalid field type")),
        HttpStatus.BAD_REQUEST);
  }
}
