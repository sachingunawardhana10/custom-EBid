package lk.customsebid.payment.service;

import lk.customsebid.payment.dto.CreatePaymentRequest;
import lk.customsebid.payment.dto.PaymentResponse;
import lk.customsebid.payment.dto.ProcessPaymentRequest;
import lk.customsebid.payment.entity.Payment;
import lk.customsebid.payment.entity.PaymentMethod;
import lk.customsebid.payment.entity.PaymentStatus;
import lk.customsebid.payment.exception.InvalidPaymentStateException;
import lk.customsebid.payment.exception.PaymentNotFoundException;
import lk.customsebid.payment.kafka.KafkaTopics;
import lk.customsebid.payment.kafka.PaymentEventPublisher;
import lk.customsebid.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventPublisher paymentEventPublisher;

    public PaymentService(PaymentRepository paymentRepository, PaymentEventPublisher paymentEventPublisher) {
        this.paymentRepository = paymentRepository;
        this.paymentEventPublisher = paymentEventPublisher;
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
        paymentEventPublisher.publish(KafkaTopics.PAYMENT_INITIATED, saved);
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

        // a cancelled payment can never be paid
        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            throw new InvalidPaymentStateException("Payment " + id + " is cancelled and cannot be processed");
        }

        // only a PENDING payment can move to PROCESSING
        changeStatus(payment, PaymentStatus.PROCESSING);

        // mock payment: no real bank, we decide the result here
        boolean fail = request != null && request.simulateFailure();
        if (fail) {
            changeStatus(payment, PaymentStatus.FAILED);
        } else {
            changeStatus(payment, PaymentStatus.SUCCESS);
            payment.setTransactionReference("MOCK-" + UUID.randomUUID());
        }

        Payment saved = paymentRepository.save(payment);

        // tell other services the payment worked
        if (saved.getStatus() == PaymentStatus.SUCCESS) {
            paymentEventPublisher.publish(KafkaTopics.PAYMENT_COMPLETED, saved);
        }

        // tell other services the payment failed
        if (saved.getStatus() == PaymentStatus.FAILED) {
            paymentEventPublisher.publish(KafkaTopics.PAYMENT_FAILED, saved);
        }
        return PaymentResponse.from(saved);
    }

    @Transactional
    public PaymentResponse cancelPayment(UUID id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + id));

        // already cancelled: just return it again
        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            return PaymentResponse.from(payment);
        }

        // only a PENDING payment can be cancelled
        changeStatus(payment, PaymentStatus.CANCELLED);

        Payment saved = paymentRepository.save(payment);
        return PaymentResponse.from(saved);
    }

    // move to a new status only if the rules allow it
    private void changeStatus(Payment payment, PaymentStatus next) {
        if (!payment.getStatus().canTransitionTo(next)) {
            throw new InvalidPaymentStateException(
                    "Payment " + payment.getId() + " cannot move from "
                            + payment.getStatus() + " to " + next);
        }
        payment.setStatus(next);
    }
}
