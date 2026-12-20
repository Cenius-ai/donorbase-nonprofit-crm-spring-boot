package org.donorbase.service;

import org.donorbase.domain.Campaign;
import org.donorbase.domain.Donation;
import org.donorbase.domain.Donor;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.web.GiftForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;

@Service
@Transactional(readOnly = true)
public class GiftService {

    private final DonationRepository donations;
    private final DonorRepository donors;
    private final CampaignRepository campaigns;

    public GiftService(DonationRepository donations, DonorRepository donors, CampaignRepository campaigns) {
        this.donations = donations;
        this.donors = donors;
        this.campaigns = campaigns;
    }

    @Transactional
    public Donation record(GiftForm form) {
        Donor donor = donors.findById(form.getDonorId()).orElseThrow(() -> new NotFoundException(
                "That donor no longer exists. Pick another donor.", "/gifts/new", "Back to the gift form"));

        Campaign campaign = null;
        if (form.getCampaignId() != null) {
            campaign = campaigns.findById(form.getCampaignId()).orElse(null);
        }

        Donation donation = new Donation();
        donation.setDonor(donor);
        donation.setCampaign(campaign);
        donation.setAmount(form.getAmount().setScale(2, RoundingMode.HALF_UP));
        donation.setDonatedAt(form.getDonatedAt());
        donation.setMethod(form.getMethod());
        donation.setNote(form.getNote() == null || form.getNote().isBlank() ? null : form.getNote().trim());
        return donations.save(donation);
    }

    /** Deletes a mis-keyed gift; totals are recomputed from the ledger so they correct themselves. */
    @Transactional
    public Donation delete(Long id) {
        Donation donation = donations.findById(id).orElseThrow(() -> new NotFoundException(
                "Gift not found. It may already have been deleted.", "/dashboard", "Back to the dashboard"));
        donations.delete(donation);
        return donation;
    }
}
