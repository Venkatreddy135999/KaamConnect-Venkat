package com.kaamconnect.dto;

import com.kaamconnect.entity.BookingStatus;
import com.kaamconnect.entity.PaymentMethod;
import com.kaamconnect.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Authorized, decrypted booking view model returned strictly to participants or admins.
 */
public record BookingViewDto(
        Long id,
        String bookingCode,
        Long customerId,
        String customerName,
        String customerPhone,
        Long workerId,
        String workerName,
        String workerPhone,
        String workerCategory,
        String workerLocation,
        String workerProfileImage,
        LocalDate serviceDate,
        LocalTime serviceTime,
        int estimatedHours,
        String decryptedAddress,
        String decryptedDescription,
        String rawAddressEnvelopePreview,
        BigDecimal hourlyRate,
        BigDecimal subtotalAmount,
        BigDecimal discountAmount,
        boolean firstUserDiscountApplied,
        BigDecimal totalAmount,
        BigDecimal workerPayout,
        BookingStatus status,
        boolean encrypted,
        String encryptionKeyVersion,
        String encryptionFingerprint,
        String cancellationReason,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        String transactionReference,
        boolean hasReview,
        LocalDateTime createdAt
) {}
