package org.donorbase.domain;

public enum DonationMethod {
    CASH("Cash"),
    CHECK("Check"),
    CARD("Card"),
    TRANSFER("Bank transfer"),
    OTHER("Other");

    private final String label;

    DonationMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
