package org.donorbase.service;

import org.donorbase.domain.Donation;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.repo.PledgeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int RECENT_GIFT_LIMIT = 8;
    private static final int CAMPAIGN_CARD_LIMIT = 4;

    private final DonationRepository donations;
    private final DonorRepository donors;
    private final CampaignRepository campaigns;
    private final PledgeRepository pledges;
    private final CampaignService campaignService;
    private final PledgeService pledgeService;

    public DashboardService(DonationRepository donations, DonorRepository donors, CampaignRepository campaigns,
                            PledgeRepository pledges, CampaignService campaignService, PledgeService pledgeService) {
        this.donations = donations;
        this.donors = donors;
        this.campaigns = campaigns;
        this.pledges = pledges;
        this.campaignService = campaignService;
        this.pledgeService = pledgeService;
    }

    public DashboardView overview() {
        int year = LocalDate.now(ZoneOffset.UTC).getYear();
        BigDecimal thisYear = donations.totalBetween(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal lastYear = donations.totalBetween(LocalDate.of(year - 1, 1, 1), LocalDate.of(year - 1, 12, 31))
                .setScale(2, RoundingMode.HALF_UP);

        List<CampaignProgress> campaignCards = campaignService.progressList().stream()
                .limit(CAMPAIGN_CARD_LIMIT)
                .toList();

        List<Donation> recentGifts = donations.findRecent(PageRequest.of(0, RECENT_GIFT_LIMIT));

        return new DashboardView(
                donations.totalRaised().setScale(2, RoundingMode.HALF_UP),
                donors.count(),
                campaigns.countByStatus(org.donorbase.domain.CampaignStatus.ACTIVE),
                pledgeService.outstandingTotal(),
                pledges.count(),
                thisYear,
                lastYear,
                yearOverYearGrowth(thisYear, lastYear),
                campaignCards,
                recentGifts,
                year);
    }

    /** Growth in percent against last year, or null when there is no last-year baseline yet. */
    public static Integer yearOverYearGrowth(BigDecimal thisYear, BigDecimal lastYear) {
        if (lastYear == null || lastYear.signum() == 0) {
            return null;
        }
        BigDecimal diff = thisYear.subtract(lastYear);
        return diff.multiply(BigDecimal.valueOf(100))
                .divide(lastYear, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public record DashboardView(BigDecimal totalRaised, long donorCount, long activeCampaigns,
                                BigDecimal outstandingPledges, long pledgeCount,
                                BigDecimal thisYearRaised, BigDecimal lastYearRaised, Integer growthPercent,
                                List<CampaignProgress> campaigns, List<Donation> recentGifts, int year) {
    }
}
