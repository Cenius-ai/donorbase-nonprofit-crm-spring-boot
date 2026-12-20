package org.donorbase.service;

import org.donorbase.domain.Campaign;
import org.donorbase.domain.Donation;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.PledgeRepository;
import org.donorbase.web.CampaignForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class CampaignService {

    private final CampaignRepository campaigns;
    private final DonationRepository donations;
    private final PledgeRepository pledges;

    public CampaignService(CampaignRepository campaigns, DonationRepository donations, PledgeRepository pledges) {
        this.campaigns = campaigns;
        this.donations = donations;
        this.pledges = pledges;
    }

    public List<CampaignProgress> progressList() {
        Map<Long, BigDecimal> raised = new HashMap<>();
        for (Object[] row : donations.sumByCampaign()) {
            raised.put((Long) row[0], (BigDecimal) row[1]);
        }
        return campaigns.findAllByOrderByCreatedAtDesc().stream()
                .map(campaign -> CampaignProgress.of(campaign, raised.getOrDefault(campaign.getId(), BigDecimal.ZERO)))
                .toList();
    }

    /** Every campaign, newest first — used to populate the gift and pledge selects. */
    public List<Campaign> allCampaigns() {
        return campaigns.findAllByOrderByCreatedAtDesc();
    }

    public Campaign find(Long id) {
        return campaigns.findById(id).orElseThrow(() -> new NotFoundException(
                "Campaign not found. It may have been deleted.", "/campaigns", "Back to campaigns"));
    }

    public CampaignDetail detail(Long id) {
        Campaign campaign = find(id);
        BigDecimal raised = donations.totalForCampaign(id).setScale(2, RoundingMode.HALF_UP);
        List<Donation> gifts = donations.findByCampaignFetchingDonor(id);
        return new CampaignDetail(CampaignProgress.of(campaign, raised), gifts);
    }

    @Transactional
    public Campaign create(CampaignForm form) {
        Campaign campaign = new Campaign();
        apply(form, campaign);
        return campaigns.save(campaign);
    }

    @Transactional
    public Campaign update(Long id, CampaignForm form) {
        Campaign campaign = find(id);
        apply(form, campaign);
        return campaigns.save(campaign);
    }

    /**
     * Deleting a campaign must not delete its gifts: the money was really given, so gifts and
     * pledges are simply detached and keep counting towards each donor's lifetime total.
     */
    @Transactional
    public void delete(Long id) {
        Campaign campaign = find(id);
        donations.detachFromCampaign(id);
        pledges.detachFromCampaign(id);
        campaigns.delete(campaign);
    }

    private void apply(CampaignForm form, Campaign campaign) {
        campaign.setName(form.getName().trim());
        campaign.setDescription(form.getDescription() == null || form.getDescription().isBlank()
                ? null : form.getDescription().trim());
        campaign.setGoalAmount(form.getGoalAmount().setScale(2, RoundingMode.HALF_UP));
        campaign.setStartDate(form.getStartDate());
        campaign.setEndDate(form.getEndDate());
        campaign.setStatus(form.getStatus());
    }

    public record CampaignDetail(CampaignProgress progress, List<Donation> gifts) {
    }
}
