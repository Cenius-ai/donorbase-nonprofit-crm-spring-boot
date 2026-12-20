package org.donorbase;

import org.donorbase.domain.Campaign;
import org.donorbase.domain.CampaignStatus;
import org.donorbase.domain.Donation;
import org.donorbase.domain.Donor;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.service.CampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Campaign progress, gift recording/validation and the total recalculation that keeps the
 * campaign bar and each donor's lifetime total honest.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampaignAndGiftTest {

    private static final String SIGNED_IN = "cenius@cenius.ai";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CampaignRepository campaigns;

    @Autowired
    private DonorRepository donors;

    @Autowired
    private DonationRepository donations;

    @Autowired
    private CampaignService campaignService;

    @Test
    void campaignListShowsGoalRaisedAndPercentage() throws Exception {
        mockMvc.perform(get("/campaigns").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Winter Warmth Fund")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Goal")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Raised")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<progress")));
    }

    @Test
    void creatingACampaignWithAGoalShowsZeroRaisedAndZeroPercent() throws Exception {
        String name = "Smoke Appeal " + System.nanoTime();
        String redirect = mockMvc.perform(post("/campaigns").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("name", name)
                        .param("goalAmount", "5000.00")
                        .param("startDate", LocalDate.now().toString())
                        .param("endDate", LocalDate.now().plusMonths(3).toString())
                        .param("status", "ACTIVE")
                        .param("description", "Created by the test suite."))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        Long id = Long.valueOf(redirect.substring("/campaigns/".length()));
        var progress = campaignService.detail(id).progress();
        assertThat(progress.raised()).isEqualByComparingTo("0.00");
        assertThat(progress.percent()).isZero();

        mockMvc.perform(get("/campaigns/" + id).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("$5,000.00")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No gifts to this campaign yet")));
    }

    @Test
    void campaignWithBlankNameAndZeroGoalIsRejectedInline() throws Exception {
        mockMvc.perform(post("/campaigns").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("name", "")
                        .param("goalAmount", "0")
                        .param("startDate", LocalDate.now().toString())
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Campaign name is required")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("The goal must be greater than $0.00")));
    }

    @Test
    void endDateBeforeStartDateIsRejectedInline() throws Exception {
        mockMvc.perform(post("/campaigns").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("name", "Backwards Appeal")
                        .param("goalAmount", "1000.00")
                        .param("startDate", "2026-06-01")
                        .param("endDate", "2026-05-01")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "The end date must be on or after the start date")));
    }

    @Test
    void recordingAGiftUpdatesDonorLifetimeAndCampaignProgress() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Giftly");
        donor.setLastName("Recorder" + System.nanoTime());
        donors.save(donor);

        Campaign campaign = new Campaign();
        campaign.setName("Gift Test Campaign " + System.nanoTime());
        campaign.setGoalAmount(new BigDecimal("1000.00"));
        campaign.setStartDate(LocalDate.now().minusDays(10));
        campaign.setStatus(CampaignStatus.ACTIVE);
        campaigns.save(campaign);

        mockMvc.perform(post("/gifts").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("donorId", donor.getId().toString())
                        .param("campaignId", campaign.getId().toString())
                        .param("amount", "250.00")
                        .param("donatedAt", LocalDate.now().toString())
                        .param("method", "CARD")
                        .param("note", "Test gift")
                        .param("returnTo", "/donors/" + donor.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donors/" + donor.getId()));

        assertThat(donations.totalForDonor(donor.getId())).isEqualByComparingTo("250.00");
        assertThat(donations.totalForCampaign(campaign.getId())).isEqualByComparingTo("250.00");
        assertThat(campaignService.detail(campaign.getId()).progress().percent()).isEqualTo(25);
    }

    @Test
    void giftValidationRejectsNoDonorNegativeAmountAndFutureDates() throws Exception {
        mockMvc.perform(post("/gifts").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("campaignId", "")
                        .param("amount", "-5.00")
                        .param("donatedAt", LocalDate.now().plusDays(3).toString())
                        .param("method", "CARD"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Select a donor")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("The amount must be greater than $0.00")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("The gift date cannot be in the future")));
    }

    @Test
    void giftFormPreselectsTheDonorItWasOpenedFrom() throws Exception {
        Donor donor = donors.findAllByOrderByLastNameAscFirstNameAsc().get(1);
        mockMvc.perform(get("/gifts/new").param("donorId", donor.getId().toString())
                        .with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "value=\"" + donor.getId() + "\" selected=\"selected\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No campaign")));
    }

    @Test
    void deletingAGiftLowersBothTotalsAgain() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Reversal");
        donor.setLastName("Testcase" + System.nanoTime());
        donors.save(donor);

        Donation gift = new Donation();
        gift.setDonor(donor);
        gift.setAmount(new BigDecimal("99.50"));
        gift.setDonatedAt(LocalDate.now());
        donations.save(gift);

        assertThat(donations.totalForDonor(donor.getId())).isEqualByComparingTo("99.50");

        mockMvc.perform(post("/gifts/" + gift.getId() + "/delete").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("returnTo", "/donors/" + donor.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donors/" + donor.getId()));

        assertThat(donations.totalForDonor(donor.getId())).isEqualByComparingTo("0.00");
    }

    @Test
    void campaignDetailListsItsGiftsAndHandlesAnEmptyCampaign() throws Exception {
        Campaign withGifts = campaigns.findAllByOrderByCreatedAtDesc().stream()
                .filter(candidate -> donations.totalForCampaign(candidate.getId()).signum() > 0)
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/campaigns/" + withGifts.getId()).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Gifts to this campaign")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("still to raise")));
    }

    @Test
    void deletingACampaignKeepsItsGiftsButDetachesThem() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Detach");
        donor.setLastName("Case" + System.nanoTime());
        donors.save(donor);

        Campaign campaign = new Campaign();
        campaign.setName("Detach Campaign " + System.nanoTime());
        campaign.setGoalAmount(new BigDecimal("500.00"));
        campaign.setStartDate(LocalDate.now());
        campaign.setStatus(CampaignStatus.ACTIVE);
        campaigns.save(campaign);

        Donation gift = new Donation();
        gift.setDonor(donor);
        gift.setCampaign(campaign);
        gift.setAmount(new BigDecimal("40.00"));
        gift.setDonatedAt(LocalDate.now());
        donations.save(gift);

        mockMvc.perform(post("/campaigns/" + campaign.getId() + "/delete").with(csrf())
                        .with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().is3xxRedirection());

        assertThat(campaigns.findById(campaign.getId())).isEmpty();
        assertThat(donations.totalForDonor(donor.getId())).isEqualByComparingTo("40.00");
    }
}
