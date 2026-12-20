package org.donorbase.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.donorbase.domain.DonationMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Backing bean for the record-a-gift form. */
public class GiftForm {

    @NotNull(message = "Select a donor")
    private Long donorId;

    private Long campaignId;

    @NotNull(message = "Enter the gift amount")
    @DecimalMin(value = "0.01", message = "The amount must be greater than $0.00")
    @Digits(integer = 10, fraction = 2, message = "Use at most 10 digits and 2 decimals")
    private BigDecimal amount;

    @NotNull(message = "Choose the gift date")
    @PastOrPresent(message = "The gift date cannot be in the future")
    private LocalDate donatedAt = LocalDate.now();

    @NotNull(message = "Choose a payment method")
    private DonationMethod method = DonationMethod.CARD;

    @Size(max = 500, message = "Keep the note under 500 characters")
    private String note;

    /** Local path to return to after saving, so a gift recorded from a donor page comes back there. */
    private String returnTo;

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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getDonatedAt() {
        return donatedAt;
    }

    public void setDonatedAt(LocalDate donatedAt) {
        this.donatedAt = donatedAt;
    }

    public DonationMethod getMethod() {
        return method;
    }

    public void setMethod(DonationMethod method) {
        this.method = method;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getReturnTo() {
        return returnTo;
    }

    public void setReturnTo(String returnTo) {
        this.returnTo = returnTo;
    }
}
