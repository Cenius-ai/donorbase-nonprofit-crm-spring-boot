package org.donorbase.service;

import org.donorbase.domain.Campaign;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A campaign plus the sums derived from its gifts (never stored on the campaign row). */
public record CampaignProgress(Campaign campaign, BigDecimal raised, int percent) {

    public static CampaignProgress of(Campaign campaign, BigDecimal raised) {
        return new CampaignProgress(campaign, raise(raised), percentOf(raised, campaign.getGoalAmount()));
    }

    public BigDecimal remaining() {
        BigDecimal remaining = campaign.getGoalAmount().subtract(raised);
        return remaining.signum() > 0 ? remaining : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    /** Bar width, clamped so an over-funded campaign still renders a full bar. */
    public int barPercent() {
        return Math.min(percent, 100);
    }

    private static BigDecimal raise(BigDecimal raised) {
        return (raised == null ? BigDecimal.ZERO : raised).setScale(2, RoundingMode.HALF_UP);
    }

    static int percentOf(BigDecimal raised, BigDecimal goal) {
        if (goal == null || goal.signum() <= 0) {
            return 0;
        }
        BigDecimal ratio = raise(raised).multiply(BigDecimal.valueOf(100))
                .divide(goal, 0, RoundingMode.HALF_UP);
        return ratio.intValue();
    }
}
