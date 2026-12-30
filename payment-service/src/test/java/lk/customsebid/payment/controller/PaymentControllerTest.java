package lk.customsebid.payment.controller;

import lk.customsebid.payment.dto.CreatePaymentRequest;
import lk.customsebid.payment.dto.PaymentResponse;
import lk.customsebid.payment.entity.PaymentMethod;
import lk.customsebid.payment.entity.PaymentStatus;
import lk.customsebid.payment.exception.InvalidPaymentStateException;
import lk.customsebid.payment.exception.PaymentNotFoundException;
import lk.customsebid.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void createPayment_returns201() throws Exception {
        UUID auctionId = UUID.randomUUID();
        UUID winnerId = UUID.randomUUID();
        PaymentResponse response = new PaymentResponse(
                UUID.randomUUID(), auctionId, winnerId, new BigDecimal("1500.00"),
                PaymentStatus.PENDING, PaymentMethod.MOCK, null, Instant.now(), Instant.now());
        when(paymentService.createPayment(any(CreatePaymentRequest.class))).thenReturn(response);

        String body = """
                {"auctionId": "%s", "winnerId": "%s", "amount": 1500.00}
                """.formatted(auctionId, winnerId);

        mockMvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createPayment_missingAmountReturns400() throws Exception {
        String body = """
                {"auctionId": "%s", "winnerId": "%s"}
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPayment_unknownIdReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.getPaymentById(id)).thenThrow(new PaymentNotFoundException("Payment not found: " + id));

        mockMvc.perform(get("/api/payments/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void processPayment_cancelledPaymentReturns409() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.processPayment(any(UUID.class), any()))
                .thenThrow(new InvalidPaymentStateException("Payment " + id + " is cancelled and cannot be processed"));

        mockMvc.perform(post("/api/payments/{id}/process", id))
                .andExpect(status().isConflict());
    }
}
