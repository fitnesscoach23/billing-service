package com.coach.billing.repository;

import com.coach.billing.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByMemberIdOrderByPaymentDateDesc(UUID memberId);
    List<Payment> findByMemberIdOrderByCreatedAtDesc(UUID memberId);
    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);
}
