package com.checkout.payment.gateway.controller;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.client.AcquiringBankClient;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.exception.AcquiringBankUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerPostTest {

  @Autowired
  private MockMvc mvc;

  @MockBean
  private AcquiringBankClient acquiringBankClient;

  private static final String VALID_PAYMENT_JSON = """
      {
        "card_number": "2222405343248877",
        "expiry_month": 4,
        "expiry_year": 2030,
        "currency": "GBP",
        "amount": 100,
        "cvv": "123"
      }
      """;

  @Test
  void whenBankAuthorizesThenReturns201WithAuthorizedStatus() throws Exception {
    BankPaymentResponse bankResponse = new BankPaymentResponse();
    bankResponse.setAuthorized(true);
    bankResponse.setAuthorizationCode("some-code");
    when(acquiringBankClient.authorize(any())).thenReturn(bankResponse);

    mvc.perform(MockMvcRequestBuilders.post("/v1/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_PAYMENT_JSON))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value("8877"))
        .andExpect(jsonPath("$.cvv").doesNotExist())
        .andExpect(jsonPath("$.card_number").doesNotExist())
        .andExpect(jsonPath("$.cardNumber").doesNotExist());
  }

  @Test
  void whenBankDeclinesThenReturns201WithDeclinedStatus() throws Exception {
    BankPaymentResponse bankResponse = new BankPaymentResponse();
    bankResponse.setAuthorized(false);
    when(acquiringBankClient.authorize(any())).thenReturn(bankResponse);

    mvc.perform(MockMvcRequestBuilders.post("/v1/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_PAYMENT_JSON))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("Declined"));
  }

  @Test
  void whenBankIsUnavailableThenReturns503() throws Exception {
    when(acquiringBankClient.authorize(any()))
        .thenThrow(new AcquiringBankUnavailableException("down", null));

    mvc.perform(MockMvcRequestBuilders.post("/v1/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_PAYMENT_JSON))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("Acquiring bank is currently unavailable"));
  }

  @Test
  void whenRequestIsInvalidThenReturns400WithRejectedStatusAndNoBankCallMade() throws Exception {
    String invalidJson = """
        {
          "card_number": "123",
          "expiry_month": 4,
          "expiry_year": 2030,
          "currency": "XXX",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/v1/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(invalidJson))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value("Rejected"))
        .andExpect(jsonPath("$.errors").isArray());

    org.mockito.Mockito.verifyNoInteractions(acquiringBankClient);
  }
}