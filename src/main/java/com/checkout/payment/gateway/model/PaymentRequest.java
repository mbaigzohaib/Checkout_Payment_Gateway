package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.validation.StrictIntegerDeserializer;
import com.checkout.payment.gateway.validation.ValidExpiry;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;
@ValidExpiry
public class PaymentRequest implements Serializable {
  @Schema(description = "Full card number", example = "2222405343248877")
  @NotBlank(message = "card_number is required")
  @Pattern(regexp = "^[0-9]{14,19}$", message = "card_number must be 14-19 numeric characters")
  @JsonProperty("card_number")
  private String cardNumber;
  @Schema(description = "Expiry month (1-12)", example = "4")
  @NotNull(message = "expiry_month is required")
  @Min(value = 1, message = "expiry_month must be between 1 and 12")
  @Max(value = 12, message = "expiry_month must be between 1 and 12")
  @JsonProperty("expiry_month")
  private Integer expiryMonth;
  @Schema(description = "Expiry year", example = "2030")
  @NotNull(message = "expiry_year is required")
  @JsonProperty("expiry_year")
  private Integer expiryYear;
  @Schema(description = "3-letter ISO currency code", example = "GBP", allowableValues = {"USD", "GBP", "EUR"})
  @NotBlank(message = "currency is required")
  @Pattern(regexp = "^(USD|GBP|EUR)$", message = "currency must be one of USD, GBP, EUR")
  private String currency;
  @Schema(description = "Amount in minor currency unit, e.g. 1050 = $10.50", example = "1050")
  @NotNull(message = "amount is required")
  @Min(value = 1, message = "amount must be a positive integer")
  @JsonDeserialize(using = StrictIntegerDeserializer.class)
  private Integer amount;
  @Schema(description = "Card verification value", example = "123")
  @NotBlank(message = "cvv is required")
  @Pattern(regexp = "^[0-9]{3,4}$", message = "cvv must be 3-4 numeric characters")
  private String cvv;

  public String getCardNumber() {
    return cardNumber;
  }

  public void setCardNumber(String cardNumber) {
    this.cardNumber = cardNumber;
  }

  public Integer getExpiryMonth() {
    return expiryMonth;
  }

  public void setExpiryMonth(Integer expiryMonth) {
    this.expiryMonth = expiryMonth;
  }

  public Integer getExpiryYear() {
    return expiryYear;
  }

  public void setExpiryYear(Integer expiryYear) {
    this.expiryYear = expiryYear;
  }

  public String getCurrency() {
    return currency;
  }

  public void setCurrency(String currency) {
    this.currency = currency;
  }

  public Integer getAmount() {
    return amount;
  }

  public void setAmount(Integer amount) {
    this.amount = amount;
  }

  public String getCvv() {
    return cvv;
  }

  public void setCvv(String cvv) {
    this.cvv = cvv;
  }

  @JsonIgnore
  public String toBankExpiryDate() {
    return String.format("%02d/%d", expiryMonth, expiryYear);
  }

  @Override
  public String toString() {
    return "PaymentRequest{" +
        "cardNumberLastFour=" + lastFourSafe() +
        ", expiryMonth=" + expiryMonth +
        ", expiryYear=" + expiryYear +
        ", currency='" + currency + '\'' +
        ", amount=" + amount +
        '}';
  }

  private String lastFourSafe() {
    if (cardNumber == null || cardNumber.length() < 4) {
      return "****";
    }
    return cardNumber.substring(cardNumber.length() - 4);
  }
}
