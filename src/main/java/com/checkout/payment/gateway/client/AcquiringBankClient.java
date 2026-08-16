package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.exception.AcquiringBankUnavailableException;
import com.checkout.payment.gateway.model.PaymentRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

@Component
public class AcquiringBankClient {

  private static final Logger LOG = LoggerFactory.getLogger(AcquiringBankClient.class);

  private final RestTemplate restTemplate;
  private final String bankBaseUrl;

  public AcquiringBankClient(RestTemplate restTemplate,
      @Value("${acquiring-bank.base-url}") String bankBaseUrl) {
    this.restTemplate = restTemplate;
    this.bankBaseUrl = bankBaseUrl;
  }

  public BankPaymentResponse authorize(PaymentRequest paymentRequest) {
    BankPaymentRequest bankRequest = new BankPaymentRequest(
        paymentRequest.getCardNumber(),
        paymentRequest.toBankExpiryDate(),
        paymentRequest.getCurrency(),
        paymentRequest.getAmount(),
        paymentRequest.getCvv()
    );

    LOG.info("Calling acquiring bank to authorize payment");

    try {
      return restTemplate.postForObject(bankBaseUrl, bankRequest, BankPaymentResponse.class);
    } catch (HttpServerErrorException.ServiceUnavailable ex) {
      LOG.error("Acquiring bank is unavailable (503)");
      throw new AcquiringBankUnavailableException("Acquiring bank is unavailable", ex);
    }
  }
}