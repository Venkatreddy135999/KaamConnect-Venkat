package com.kaamconnect.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * End-to-end encrypted post-booking message exchanged between customer and worker.
 */
@Entity
@Table(name = "booking_messages", indexes = {
        @Index(name = "idx_bmsg_booking", columnList = "booking_id, sent_at")
})
public class BookingMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(name = "encrypted_content", nullable = false, columnDefinition = "TEXT")
    private String encryptedContent;

    @Column(name = "iv_base64", nullable = false, length = 64)
    private String ivBase64;

    @Column(name = "key_version", nullable = false, length = 16)
    private String keyVersion = "v1";

    @Column(name = "sent_at", nullable = false, updatable = false)
    private LocalDateTime sentAt;

    @PrePersist
    protected void onSend() {
        if (this.sentAt == null) this.sentAt = LocalDateTime.now();
    }

    public BookingMessage() {}

    public BookingMessage(Booking booking, User sender, String encryptedContent, String ivBase64, String keyVersion) {
        this.booking = booking;
        this.sender = sender;
        this.encryptedContent = encryptedContent;
        this.ivBase64 = ivBase64;
        this.keyVersion = keyVersion;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public User getSender() { return sender; }
    public void setSender(User sender) { this.sender = sender; }

    public String getEncryptedContent() { return encryptedContent; }
    public void setEncryptedContent(String encryptedContent) { this.encryptedContent = encryptedContent; }

    public String getIvBase64() { return ivBase64; }
    public void setIvBase64(String ivBase64) { this.ivBase64 = ivBase64; }

    public String getKeyVersion() { return keyVersion; }
    public void setKeyVersion(String keyVersion) { this.keyVersion = keyVersion; }

    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
}
