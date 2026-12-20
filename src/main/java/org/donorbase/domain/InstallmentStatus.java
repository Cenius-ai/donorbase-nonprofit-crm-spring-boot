package org.donorbase.domain;

public enum InstallmentStatus {
    DUE("Due"),
    PAID("Paid");

    private final String label;

    InstallmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
