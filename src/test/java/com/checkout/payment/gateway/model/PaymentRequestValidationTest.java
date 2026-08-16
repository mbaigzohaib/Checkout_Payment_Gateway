package com.checkout.payment.gateway.model;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.YearMonth;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PaymentRequestValidationTest {

  private static ValidatorFactory factory;
  private static Validator validator;

  @BeforeAll
  static void setUp() {
    factory = Validation.buildDefaultValidatorFactory();
    validator = factory.getValidator();
  }

  @AfterAll
  static void tearDown() {
    factory.close();
  }

  @Test
  void aFullyValidRequestHasNoViolations() {
    Set<ConstraintViolation<PaymentRequest>> violations = validator.validate(validRequest());
    assertThat(violations).isEmpty();
  }

  @Test
  void cardNumberTooShortIsRejected() {
    PaymentRequest request = validRequest();
    request.setCardNumber("123456789012"); // 12 digits, below the 14 minimum

    assertThat(hasViolationOn(request, "cardNumber")).isTrue();
  }

  @Test
  void cardNumberWithLettersIsRejected() {
    PaymentRequest request = validRequest();
    request.setCardNumber("1234abcd12345678");

    assertThat(hasViolationOn(request, "cardNumber")).isTrue();
  }

  @Test
  void expiryMonthOutOfRangeIsRejected() {
    PaymentRequest request = validRequest();
    request.setExpiryMonth(13);

    assertThat(hasViolationOn(request, "expiryMonth")).isTrue();
  }

  @Test
  void expiryInThePastIsRejected() {
    PaymentRequest request = validRequest();
    YearMonth lastMonth = YearMonth.now().minusMonths(1);
    request.setExpiryMonth(lastMonth.getMonthValue());
    request.setExpiryYear(lastMonth.getYear());

    assertThat(hasViolationOn(request, "expiryYear")).isTrue();
  }

  @Test
  void expiryInTheCurrentMonthIsValid() {
    PaymentRequest request = validRequest();
    YearMonth thisMonth = YearMonth.now();
    request.setExpiryMonth(thisMonth.getMonthValue());
    request.setExpiryYear(thisMonth.getYear());

    assertThat(hasViolationOn(request, "expiryYear")).isFalse();
  }

  @Test
  void unsupportedCurrencyIsRejected() {
    PaymentRequest request = validRequest();
    request.setCurrency("JPY");

    assertThat(hasViolationOn(request, "currency")).isTrue();
  }

  @Test
  void negativeAmountIsRejected() {
    PaymentRequest request = validRequest();
    request.setAmount(-100);

    assertThat(hasViolationOn(request, "amount")).isTrue();
  }

  @Test
  void cvvWithThreeDigitsIsValid() {
    PaymentRequest request = validRequest();
    request.setCvv("123");

    assertThat(hasViolationOn(request, "cvv")).isFalse();
  }

  @Test
  void cvvWithFiveDigitsIsRejected() {
    PaymentRequest request = validRequest();
    request.setCvv("12345");

    assertThat(hasViolationOn(request, "cvv")).isTrue();
  }

  private boolean hasViolationOn(PaymentRequest request, String propertyName) {
    return validator.validate(request).stream()
        .anyMatch(v -> v.getPropertyPath().toString().equals(propertyName));
  }

  private PaymentRequest validRequest() {
    PaymentRequest request = new PaymentRequest();
    request.setCardNumber("2222405343248877");
    request.setExpiryMonth(4);
    request.setExpiryYear(YearMonth.now().getYear() + 2);
    request.setCurrency("GBP");
    request.setAmount(100);
    request.setCvv("123");
    return request;
  }
}