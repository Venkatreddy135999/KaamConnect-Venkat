package com.kaamconnect.entity;

public enum PaymentMethod {
    UPI("UPI (GPay / PhonePe / Paytm)"),
    CARD("Credit / Debit Card"),
    NET_BANKING("Net Banking"),
    CASH_ON_COMPLETION("Cash on Completion");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
