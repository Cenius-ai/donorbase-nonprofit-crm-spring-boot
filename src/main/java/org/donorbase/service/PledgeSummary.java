package org.donorbase.service;

import org.donorbase.domain.Pledge;
import org.donorbase.domain.PledgeInstallment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** A pledge with its paid/outstanding sums derived from the persisted installment rows. */
public record PledgeSummary(Pledge pledge, BigDecimal paid, BigDecimal outstanding, int percent) {

    public static PledgeSummary of(Pledge pledge, List<PledgeInstallment> installments) {
        BigDecimal paid = installments.stream()
                .filter(PledgeInstallment::isPaid)
                .map(PledgeInstallment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal outstanding = installments.stream()
                .filter(installment -> !installment.isPaid())
                .map(PledgeInstallment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new PledgeSummary(pledge, paid, outstanding,
                CampaignProgress.percentOf(paid, pledge.getTotalAmount()));
    }

    /** True when every installment of the schedule has been paid. */
    public boolean fullyPaid() {
        return outstanding.signum() == 0;
    }

    public int barPercent() {
        return Math.min(percent, 100);
    }
}
