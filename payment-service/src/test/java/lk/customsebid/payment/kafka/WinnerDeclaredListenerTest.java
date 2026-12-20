package lk.customsebid.payment.kafka;

import lk.customsebid.payment.dto.CreatePaymentRequest;
import lk.customsebid.payment.repository.PaymentRepository;
import lk.customsebid.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WinnerDeclaredListenerTest {

    @Mock
    private PaymentService paymentService;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private WinnerDeclaredListener listener;

    @Test
    void onWinnerDeclared_createsPaymentForTheWinner() {
        UUID auctionId = UUID.randomUUID();
        UUID winnerId = UUID.randomUUID();
        WinnerDeclaredEvent event = new WinnerDeclaredEvent(
                auctionId, winnerId, UUID.randomUUID(), new BigDecimal("2500.00"));
        when(paymentRepository.existsByAuctionId(auctionId)).thenReturn(false);

        listener.onWinnerDeclared(event);

        // check the request the listener built from the event
        ArgumentCaptor<CreatePaymentRequest> captor = ArgumentCaptor.forClass(CreatePaymentRequest.class);
        verify(paymentService).createPayment(captor.capture());
        CreatePaymentRequest request = captor.getValue();
        assertThat(request.auctionId()).isEqualTo(auctionId);
        assertThat(request.winnerId()).isEqualTo(winnerId);
        assertThat(request.amount()).isEqualByComparingTo("2500.00");
        assertThat(request.paymentMethod()).isNull();
    }

    @Test
    void onWinnerDeclared_duplicateEventIsSkipped() {
        UUID auctionId = UUID.randomUUID();
        WinnerDeclaredEvent event = new WinnerDeclaredEvent(
                auctionId, UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("2500.00"));
        when(paymentRepository.existsByAuctionId(auctionId)).thenReturn(true);

        listener.onWinnerDeclared(event);

        verify(paymentService, never()).createPayment(any(CreatePaymentRequest.class));
    }
}
