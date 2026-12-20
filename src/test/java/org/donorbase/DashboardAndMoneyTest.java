package org.donorbase;

import org.donorbase.domain.Campaign;
import org.donorbase.domain.CampaignStatus;
import org.donorbase.domain.Donation;
import org.donorbase.domain.Donor;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.service.CampaignProgress;
import org.donorbase.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The public front door serves HTML, and every dashboard figure is derived from the ledger.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardAndMoneyTest {

    private static final String SIGNED_IN = "cenius@cenius.ai";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DashboardService dashboard;

    @Autowired
    private DonationRepository donations;

    @Autowired
    private DonorRepository donors;

    @Autowired
    private CampaignRepository campaigns;

    @Test
    void publicRootServesTheLandingPageAsHtml() throws Exception {
        String topCampaign = dashboard.overview().campaigns().get(0).campaign().getName();

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Donorbase")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Raised to date")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(topCampaign)));
    }

    @Test
    void everyPublicRootAliasServesHtml() throws Exception {
        for (String path : new String[] { "/index.html", "/home", "/app" }) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("Donorbase")));
        }
    }

    @Test
    void dashboardTotalsMatchTheLedger() throws Exception {
        var view = dashboard.overview();
        assertThat(view.totalRaised()).isEqualByComparingTo(donations.totalRaised());
        assertThat(view.donorCount()).isEqualTo(donors.count());

        mockMvc.perform(get("/dashboard").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Total raised")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Recent gifts")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Campaign progress")));
    }

    @Test
    void dashboardRendersCampaignProgressAndRecentGifts() throws Exception {
        var view = dashboard.overview();
        String topCampaign = view.campaigns().get(0).campaign().getName();

        mockMvc.perform(get("/dashboard").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(topCampaign)))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Outstanding pledges")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("glyph-list")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Recent gifts")));
    }

    @Test
    void progressPercentageIsRoundedHalfUp() {
        Campaign campaign = new Campaign();
        campaign.setGoalAmount(new BigDecimal("300.00"));
        CampaignProgress progress = CampaignProgress.of(campaign, new BigDecimal("100.00"));
        assertThat(progress.percent()).isEqualTo(33);

        CampaignProgress half = CampaignProgress.of(campaign, new BigDecimal("150.00"));
        assertThat(half.percent()).isEqualTo(50);
    }

    @Test
    void anOverFundedCampaignKeepsItsRealPercentageButACappedBar() {
        Campaign campaign = new Campaign();
        campaign.setGoalAmount(new BigDecimal("1000.00"));
        CampaignProgress progress = CampaignProgress.of(campaign, new BigDecimal("1250.00"));
        assertThat(progress.percent()).isEqualTo(125);
        assertThat(progress.barPercent()).isEqualTo(100);
        assertThat(progress.remaining()).isEqualByComparingTo("0.00");
    }

    @Test
    void aCampaignWithASingleGiftComputesExactCents() {
        Donor donor = new Donor();
        donor.setFirstName("Penny");
        donor.setLastName("Exact" + System.nanoTime());
        donors.save(donor);

        Campaign campaign = new Campaign();
        campaign.setName("Cents Campaign " + System.nanoTime());
        campaign.setGoalAmount(new BigDecimal("999.99"));
        campaign.setStartDate(LocalDate.now());
        campaign.setStatus(CampaignStatus.ACTIVE);
        campaigns.save(campaign);

        Donation gift = new Donation();
        gift.setDonor(donor);
        gift.setCampaign(campaign);
        gift.setAmount(new BigDecimal("333.33"));
        gift.setDonatedAt(LocalDate.now());
        donations.save(gift);

        assertThat(donations.totalForCampaign(campaign.getId())).isEqualByComparingTo("333.33");
        assertThat(CampaignProgress.of(campaign, new BigDecimal("333.33")).percent()).isEqualTo(33);
    }

    @Test
    void yearOverYearGrowthHandlesAMissingBaseline() {
        assertThat(DashboardService.yearOverYearGrowth(new BigDecimal("100.00"), BigDecimal.ZERO)).isNull();
        assertThat(DashboardService.yearOverYearGrowth(new BigDecimal("150.00"), new BigDecimal("100.00")))
                .isEqualTo(50);
        assertThat(DashboardService.yearOverYearGrowth(new BigDecimal("50.00"), new BigDecimal("100.00")))
                .isEqualTo(-50);
    }

    @Test
    void unmappedPathReturns404() throws Exception {
        mockMvc.perform(get("/this-route-does-not-exist").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void healthEndpointAnswersOk() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
    }
}
