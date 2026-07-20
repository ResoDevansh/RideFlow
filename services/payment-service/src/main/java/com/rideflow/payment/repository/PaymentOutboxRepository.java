package com.rideflow.payment.repository;

import com.rideflow.payment.model.PaymentOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PaymentOutboxRepository extends JpaRepository<PaymentOutbox, UUID> {
    List<PaymentOutbox> findByPublishedFalseOrderByCreatedAtAsc();
}
