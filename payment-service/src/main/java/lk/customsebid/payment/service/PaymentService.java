package lk.customsebid.payment.service;

import lk.customsebid.payment.dto.CreatePaymentRequest;
import lk.customsebid.payment.dto.PaymentResponse;
import lk.customsebid.payment.dto.ProcessPaymentRequest;
import lk.customsebid.payment.entity.Payment;
import lk.customsebid.payment.entity.PaymentMethod;
import lk.customsebid.payment.entity.PaymentStatus;
import lk.customsebid.payment.exception.InvalidPaymentStateException;
import lk.customsebid.payment.exception.PaymentNotFoundException;
import lk.customsebid.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        Payment payment = new Payment();
        payment.setAuctionId(request.auctionId());
        payment.setWinnerId(request.winnerId());
        payment.setAmount(request.amount());
        payment.setStatus(PaymentStatus.PENDING);

        // use MOCK when no method is given
        if (request.paymentMethod() != null) {
            payment.setPaymentMethod(request.paymentMethod());
        } else {
            payment.setPaymentMethod(PaymentMethod.MOCK);
        }

        Payment saved = paymentRepository.save(payment);
        return PaymentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(UUID id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + id));
        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse processPayment(UUID id, ProcessPaymentRequest request) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + id));

        // already paid: return it again, do not pay twice
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return PaymentResponse.from(payment);
        }

        // only a PENDING payment can be processed
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new InvalidPaymentStateException(
                    "Payment " + id + " cannot be processed in status " + payment.getStatus());
        }

        payment.setStatus(PaymentStatus.PROCESSING);

        // mock payment: no real bank, we decide the result here
        boolean fail = request != null && request.simulateFailure();
        if (fail) {
            payment.setStatus(PaymentStatus.FAILED);
        } else {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setTransactionReference("MOCK-" + UUID.randomUUID());
        }

        Payment saved = paymentRepository.save(payment);
        return PaymentResponse.from(saved);
    }
}
