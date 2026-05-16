package com.coach.billing.service;

import com.coach.billing.entity.Payment;
import com.coach.billing.exception.PaymentNotFoundException;
import com.coach.billing.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private SubscriptionService subscriptionService;

    @Mock
    private RazorpayClientService razorpayClientService;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void deletePaymentSoftDeletesMatchingPayment() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .id(paymentId)
                .memberId(UUID.randomUUID())
                .coachEmail("coach@example.com")
                .amount(BigDecimal.TEN)
                .mode("MANUAL")
                .gateway("MANUAL")
                .createdAt(Instant.now())
                .build();

        when(paymentRepository.findByIdAndCoachEmailAndDeletedAtIsNull(paymentId, "coach@example.com"))
                .thenReturn(Optional.of(payment));

        paymentService.deletePayment("coach@example.com", paymentId);

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        assertNotNull(captor.getValue().getDeletedAt());
    }

    @Test
    void deletePaymentThrowsWhenMissing() {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepository.findByIdAndCoachEmailAndDeletedAtIsNull(paymentId, "coach@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class,
                () -> paymentService.deletePayment("coach@example.com", paymentId));
    }

    @Test
    void historyExcludesDeletedPayments() {
        UUID memberId = UUID.randomUUID();
        List<Payment> payments = List.of(
                Payment.builder().id(UUID.randomUUID()).createdAt(Instant.now()).build()
        );

        when(paymentRepository.findByMemberIdAndDeletedAtIsNullOrderByCreatedAtDesc(memberId))
                .thenReturn(payments);

        assertEquals(payments, paymentService.history(memberId));
    }
}
