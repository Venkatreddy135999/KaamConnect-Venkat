package com.kaamconnect.dto;

import java.time.LocalDateTime;

public record BookingMessageDto(
        Long id,
        Long senderId,
        String senderName,
        String senderRole,
        String content,
        String ciphertextPreview,
        LocalDateTime sentAt
) {}
