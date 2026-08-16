package com.checkout.payment.gateway.exception;

public class RecordNotFoundException extends BusinessException {
  public RecordNotFoundException(String message) {
    super(message);
  }
}
