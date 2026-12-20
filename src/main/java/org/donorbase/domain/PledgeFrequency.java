package org.donorbase.domain;

public enum PledgeFrequency {
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    ANNUAL("Annual");

    private final String label;

    PledgeFrequency(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
