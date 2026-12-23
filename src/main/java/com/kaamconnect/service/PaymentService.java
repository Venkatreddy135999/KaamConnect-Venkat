package com.kaamconnect.service;

import com.kaamconnect.entity.Booking;
import com.kaamconnect.entity.Payment;
import com.kaamconnect.entity.PaymentMethod;
import com.kaamconnect.entity.PaymentStatus;
import com.kaamconnect.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment createForBooking(Booking booking, PaymentMethod method) {
        String ref = "KC-TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        PaymentStatus initialStatus = PaymentStatus.PENDING;
        Payment payment = new Payment(booking, booking.getTotalAmount(), method, initialStatus, ref);
        return paymentRepository.save(payment);
    }

    @Transactional
    public void markPaid(Long bookingId) {
        paymentRepository.findByBookingId(bookingId).ifPresent(p -> {
            p.setPaymentStatus(PaymentStatus.PAID);
            p.setPaidAt(LocalDateTime.now());
            paymentRepository.save(p);
        });
    }

    @Transactional
    public void markRefundedIfPaid(Long bookingId) {
        paymentRepository.findByBookingId(bookingId).ifPresent(p -> {
            if (p.getPaymentStatus() == PaymentStatus.PAID) {
                p.setPaymentStatus(PaymentStatus.REFUNDED);
            } else {
                p.setPaymentStatus(PaymentStatus.FAILED);
            }
            paymentRepository.save(p);
        });
    }

    @Transactional(readOnly = true)
    public BigDecimal totalPaid() {
        return paymentRepository.sumAmountByStatus(PaymentStatus.PAID);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalPending() {
        return paymentRepository.sumAmountByStatus(PaymentStatus.PENDING);
    }
}
