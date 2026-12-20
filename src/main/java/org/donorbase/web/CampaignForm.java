package org.donorbase.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.donorbase.domain.Campaign;
import org.donorbase.domain.CampaignStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Backing bean for the create/edit campaign form. */
public class CampaignForm {

    @NotBlank(message = "Campaign name is required")
    @Size(max = 160, message = "Keep the name under 160 characters")
    private String name;

    @Size(max = 4000, message = "Keep the description under 4000 characters")
    private String description;

    @NotNull(message = "Enter a goal amount")
    @DecimalMin(value = "0.01", message = "The goal must be greater than $0.00")
    @Digits(integer = 10, fraction = 2, message = "Use at most 10 digits and 2 decimals")
    private BigDecimal goalAmount;

    @NotNull(message = "Choose a start date")
    private LocalDate startDate = LocalDate.now();

    private LocalDate endDate;

    @NotNull(message = "Choose a status")
    private CampaignStatus status = CampaignStatus.ACTIVE;

    public static CampaignForm from(Campaign campaign) {
        CampaignForm form = new CampaignForm();
        form.setName(campaign.getName());
        form.setDescription(campaign.getDescription());
        form.setGoalAmount(campaign.getGoalAmount());
        form.setStartDate(campaign.getStartDate());
        form.setEndDate(campaign.getEndDate());
        form.setStatus(campaign.getStatus());
        return form;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getGoalAmount() {
        return goalAmount;
    }

    public void setGoalAmount(BigDecimal goalAmount) {
        this.goalAmount = goalAmount;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public CampaignStatus getStatus() {
        return status;
    }

    public void setStatus(CampaignStatus status) {
        this.status = status;
    }
}
