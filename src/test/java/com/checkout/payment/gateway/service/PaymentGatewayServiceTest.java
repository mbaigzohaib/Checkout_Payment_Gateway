package com.checkout.payment.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.client.AcquiringBankClient;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.AcquiringBankUnavailableException;
import com.checkout.payment.gateway.model.PaymentRequest;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentGatewayServiceTest {

  @Mock
  private PaymentsRepository paymentsRepository;

  @Mock
  private AcquiringBankClient acquiringBankClient;

  @InjectMocks
  private PaymentGatewayService paymentGatewayService;

  @Test
  void whenBankAuthorizesThenPaymentIsSavedAsAuthorized() {
    PaymentRequest request = validRequest();
    BankPaymentResponse bankResponse = new BankPaymentResponse();
    bankResponse.setAuthorized(true);
    bankResponse.setAuthorizationCode("some-auth-code");
    when(acquiringBankClient.authorize(request)).thenReturn(bankResponse);

    PaymentResponse result = paymentGatewayService.processPayment(request);

    assertThat(result.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    assertThat(result.getCardNumberLastFour()).isEqualTo("8877");
    assertThat(result.getCurrency()).isEqualTo("GBP");
    assertThat(result.getAmount()).isEqualTo(100);
    verify(paymentsRepository).add(result);
  }

  @Test
  void whenBankDeclinesThenPaymentIsSavedAsDeclined() {
    PaymentRequest request = validRequest();
    BankPaymentResponse bankResponse = new BankPaymentResponse();
    bankResponse.setAuthorized(false);
    when(acquiringBankClient.authorize(request)).thenReturn(bankResponse);

    PaymentResponse result = paymentGatewayService.processPayment(request);

    assertThat(result.getStatus()).isEqualTo(PaymentStatus.DECLINED);
    verify(paymentsRepository).add(result);
  }

  @Test
  void whenBankIsUnavailableThenExceptionPropagatesAndNothingIsSaved() {
    PaymentRequest request = validRequest();
    when(acquiringBankClient.authorize(request))
        .thenThrow(new AcquiringBankUnavailableException("down", null));

    assertThatThrownBy(() -> paymentGatewayService.processPayment(request))
        .isInstanceOf(AcquiringBankUnavailableException.class);

    verifyNoPaymentWasSaved();
  }

  private void verifyNoPaymentWasSaved() {
    org.mockito.Mockito.verifyNoInteractions(paymentsRepository);
  }

  private PaymentRequest validRequest() {
    PaymentRequest request = new PaymentRequest();
    request.setCardNumber("2222405343248877");
    request.setExpiryMonth(4);
    request.setExpiryYear(2030);
    request.setCurrency("GBP");
    request.setAmount(100);
    request.setCvv("123");
    return request;
  }
}