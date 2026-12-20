package org.donorbase.domain;

public enum CampaignStatus {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    DRAFT("Draft");

    private final String label;

    CampaignStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
