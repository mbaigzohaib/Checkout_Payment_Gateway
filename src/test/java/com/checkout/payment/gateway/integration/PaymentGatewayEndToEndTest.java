package com.checkout.payment.gateway.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.InetSocketAddress;
import java.net.Socket;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * True end-to-end tests that exercise the REAL acquiring bank simulator over HTTP
 * (no mocking). Requires `docker-compose up -d` to be running.
 * Automatically skips (rather than fails) if the simulator isn't reachable, so this
 * suite is safe to leave enabled even in environments without Docker.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayEndToEndTest {

  @Autowired
  private MockMvc mvc;

  @BeforeEach
  void assumeBankSimulatorIsRunning() {
    Assumptions.assumeTrue(isReachable("localhost", 8080),
        "Skipping: bank simulator not running on localhost:8080 (run `docker-compose up -d`)");
  }

  @Test
  void oddCardNumberIsAuthorizedByRealBankSimulator() throws Exception {
    String json = paymentJson("2222405343248877"); // ends in 7 - odd

    mvc.perform(MockMvcRequestBuilders.post("/v1/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("Authorized"));
  }

  @Test
  void evenCardNumberIsDeclinedByRealBankSimulator() throws Exception {
    String json = paymentJson("2222405343248878"); // ends in 8 - even

    mvc.perform(MockMvcRequestBuilders.post("/v1/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("Declined"));
  }

  @Test
  void cardNumberEndingInZeroReturns503FromRealBankSimulator() throws Exception {
    String json = paymentJson("2222405343248870"); // ends in 0 - simulator returns 503

    mvc.perform(MockMvcRequestBuilders.post("/v1/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json))
        .andExpect(status().isServiceUnavailable());
  }

  private String paymentJson(String cardNumber) {
    return """
        {
          "card_number": "%s",
          "expiry_month": 4,
          "expiry_year": 2030,
          "currency": "GBP",
          "amount": 100,
          "cvv": "123"
        }
        """.formatted(cardNumber);
  }

  private boolean isReachable(String host, int port) {
    try (Socket socket = new Socket()) {
      socket.connect(new InetSocketAddress(host, port), 500);
      return true;
    } catch (Exception e) {
      return false;
    }
  }
}