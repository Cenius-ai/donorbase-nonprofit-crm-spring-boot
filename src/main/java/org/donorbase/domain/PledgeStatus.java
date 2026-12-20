package org.donorbase.domain;

public enum PledgeStatus {
    ACTIVE("Active"),
    FULFILLED("Fulfilled"),
    CANCELLED("Cancelled");

    private final String label;

    PledgeStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
