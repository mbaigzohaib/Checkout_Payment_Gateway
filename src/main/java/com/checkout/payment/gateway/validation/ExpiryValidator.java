package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.model.PaymentRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.YearMonth;

public class ExpiryValidator implements ConstraintValidator<ValidExpiry, PaymentRequest> {

  @Override
  public boolean isValid(PaymentRequest request, ConstraintValidatorContext context) {
    Integer month = request.getExpiryMonth();
    Integer year = request.getExpiryYear();

    if (month == null || year == null || month < 1 || month > 12) {
      // Missing or out-of-range month/year is already reported individually
      // by @NotNull/@Min/@Max on those fields — avoid crashing here.
      return true;
    }

    YearMonth expiry = YearMonth.of(year, month);
    boolean isValid = !expiry.isBefore(YearMonth.now());

    if (!isValid) {
      context.disableDefaultConstraintViolation();
      context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
          .addPropertyNode("expiryYear")
          .addConstraintViolation();
    }

    return isValid;
  }
}