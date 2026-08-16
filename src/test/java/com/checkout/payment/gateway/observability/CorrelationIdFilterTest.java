package com.checkout.payment.gateway.observability;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class CorrelationIdFilterTest {

  @Autowired
  private MockMvc mvc;

  @Test
  void whenNoCorrelationIdSentThenOneIsGenerated() throws Exception {
    mvc.perform(MockMvcRequestBuilders.get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(header().exists(CorrelationIdFilter.CORRELATION_ID_HEADER));
  }

  @Test
  void whenCorrelationIdSentThenItIsEchoedBackUnchanged() throws Exception {
    String incomingId = "my-test-id-123";

    mvc.perform(MockMvcRequestBuilders.get("/actuator/health")
            .header(CorrelationIdFilter.CORRELATION_ID_HEADER, incomingId))
        .andExpect(status().isOk())
        .andExpect(header().string(CorrelationIdFilter.CORRELATION_ID_HEADER, incomingId));
  }
}