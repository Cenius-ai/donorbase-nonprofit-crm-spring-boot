package org.donorbase.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.donorbase.domain.PledgeFrequency;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Backing bean for the new-pledge form. */
public class PledgeForm {

    @NotNull(message = "Select a donor")
    private Long donorId;

    private Long campaignId;

    @NotNull(message = "Enter the pledged total")
    @DecimalMin(value = "0.01", message = "The total must be greater than $0.00")
    @Digits(integer = 10, fraction = 2, message = "Use at most 10 digits and 2 decimals")
    private BigDecimal totalAmount;

    @NotNull(message = "Enter how many installments")
    @Min(value = 1, message = "Use at least 1 installment")
    @Max(value = 60, message = "Use at most 60 installments")
    private Integer installmentCount = 12;

    @NotNull(message = "Choose a frequency")
    private PledgeFrequency frequency = PledgeFrequency.MONTHLY;

    @NotNull(message = "Choose a start date")
    private LocalDate startDate = LocalDate.now();

    public Long getDonorId() {
        return donorId;
    }

    public void setDonorId(Long donorId) {
        this.donorId = donorId;
    }

    public Long getCampaignId() {
        return campaignId;
    }

    public void setCampaignId(Long campaignId) {
        this.campaignId = campaignId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public Integer getInstallmentCount() {
        return installmentCount;
    }

    public void setInstallmentCount(Integer installmentCount) {
        this.installmentCount = installmentCount;
    }

    public PledgeFrequency getFrequency() {
        return frequency;
    }

    public void setFrequency(PledgeFrequency frequency) {
        this.frequency = frequency;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }
}
