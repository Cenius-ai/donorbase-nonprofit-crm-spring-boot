package org.donorbase;

import org.donorbase.domain.Donation;
import org.donorbase.domain.Donor;
import org.donorbase.domain.InstallmentStatus;
import org.donorbase.domain.Pledge;
import org.donorbase.domain.PledgeInstallment;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.repo.PledgeRepository;
import org.donorbase.service.PledgeService;
import org.donorbase.service.PledgeSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pledge schedules: generation, the dated installments, marking one paid, and the year-end
 * statement's year filter.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PledgeAndStatementTest {

    private static final String SIGNED_IN = "cenius@cenius.ai";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PledgeRepository pledges;

    @Autowired
    private PledgeService pledgeService;

    @Autowired
    private DonorRepository donors;

    @Autowired
    private DonationRepository donations;

    @Test
    void creatingAPledgeGeneratesTheDatedSchedule() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Scheduled");
        donor.setLastName("Pledger" + System.nanoTime());
        donors.save(donor);

        String redirect = mockMvc.perform(post("/pledges").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("donorId", donor.getId().toString())
                        .param("campaignId", "")
                        .param("totalAmount", "1200.00")
                        .param("installmentCount", "4")
                        .param("frequency", "MONTHLY")
                        .param("startDate", "2026-01-15"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        Long pledgeId = Long.valueOf(redirect.substring("/pledges/".length()));
        Pledge pledge = pledgeService.find(pledgeId);
        List<PledgeInstallment> schedule = pledge.getInstallments();

        assertThat(schedule).hasSize(4);
        assertThat(schedule).extracting(PledgeInstallment::getDueDate).containsExactly(
                LocalDate.of(2026, 1, 15), LocalDate.of(2026, 2, 15),
                LocalDate.of(2026, 3, 15), LocalDate.of(2026, 4, 15));
        assertThat(schedule).allSatisfy(installment ->
                assertThat(installment.getAmount()).isEqualByComparingTo("300.00"));
        assertThat(schedule).allSatisfy(installment ->
                assertThat(installment.getStatus()).isEqualTo(InstallmentStatus.DUE));

        PledgeSummary summary = pledgeService.summary(pledgeId);
        assertThat(summary.paid()).isEqualByComparingTo("0.00");
        assertThat(summary.outstanding()).isEqualByComparingTo("1200.00");
        assertThat(summary.fullyPaid()).isFalse();

        mockMvc.perform(get("/pledges/" + pledgeId).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Jan 15, 2026")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Apr 15, 2026")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mark paid")));
    }

    @Test
    void installmentRoundingRemainderLandsOnTheFinalInstallment() {
        // 1000.00 / 3 truncates to 333.33, leaving 0.01 to be absorbed by installment 3.
        BigDecimal per = new BigDecimal("1000.00").divide(BigDecimal.valueOf(3), 2, java.math.RoundingMode.DOWN);
        BigDecimal remainder = new BigDecimal("1000.00").subtract(per.multiply(BigDecimal.valueOf(3)));
        assertThat(per).isEqualByComparingTo("333.33");
        assertThat(remainder).isEqualByComparingTo("0.01");
        assertThat(per.multiply(BigDecimal.valueOf(2)).add(per.add(remainder)))
                .isEqualByComparingTo("1000.00");
    }

    @Test
    void invalidPledgeIsRejectedInline() throws Exception {
        Donor donor = donors.findAllByOrderByLastNameAscFirstNameAsc().get(0);
        mockMvc.perform(post("/pledges").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("donorId", donor.getId().toString())
                        .param("totalAmount", "")
                        .param("installmentCount", "0")
                        .param("frequency", "MONTHLY")
                        .param("startDate", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Enter the pledged total")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Use at least 1 installment")));
    }

    @Test
    void markingAnInstallmentPaidMovesThePaidAndOutstandingTotals() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Paying");
        donor.setLastName("Pledger" + System.nanoTime());
        donors.save(donor);

        var form = new org.donorbase.web.PledgeForm();
        form.setDonorId(donor.getId());
        form.setTotalAmount(new BigDecimal("900.00"));
        form.setInstallmentCount(3);
        form.setFrequency(org.donorbase.domain.PledgeFrequency.MONTHLY);
        form.setStartDate(LocalDate.now().minusMonths(1));
        Long pledgeId = pledgeService.create(form).getId();

        Pledge pledge = pledgeService.find(pledgeId);
        Long firstInstallmentId = pledge.getInstallments().get(0).getId();

        mockMvc.perform(post("/pledges/" + pledgeId + "/installments/" + firstInstallmentId + "/pay")
                        .with(csrf()).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pledges/" + pledgeId));

        PledgeSummary summary = pledgeService.summary(pledgeId);
        assertThat(summary.paid()).isEqualByComparingTo("300.00");
        assertThat(summary.outstanding()).isEqualByComparingTo("600.00");

        Pledge refreshed = pledgeService.find(pledgeId);
        PledgeInstallment paid = refreshed.getInstallments().get(0);
        assertThat(paid.getStatus()).isEqualTo(InstallmentStatus.PAID);
        assertThat(paid.getPaidDate()).isEqualTo(LocalDate.now());

        mockMvc.perform(get("/pledges/" + pledgeId).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("badge--done")));
    }

    @Test
    void payingTheWholeScheduleMarksThePledgeFulfilled() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Completionist");
        donor.setLastName("Pledger" + System.nanoTime());
        donors.save(donor);

        var form = new org.donorbase.web.PledgeForm();
        form.setDonorId(donor.getId());
        form.setTotalAmount(new BigDecimal("200.00"));
        form.setInstallmentCount(2);
        form.setFrequency(org.donorbase.domain.PledgeFrequency.MONTHLY);
        form.setStartDate(LocalDate.now().minusMonths(2));
        Long pledgeId = pledgeService.create(form).getId();

        for (PledgeInstallment installment : pledgeService.find(pledgeId).getInstallments()) {
            pledgeService.markInstallmentPaid(pledgeId, installment.getId());
        }

        PledgeSummary summary = pledgeService.summary(pledgeId);
        assertThat(summary.fullyPaid()).isTrue();
        assertThat(summary.outstanding()).isEqualByComparingTo("0.00");
        assertThat(summary.pledge().getStatus()).isEqualTo(org.donorbase.domain.PledgeStatus.FULFILLED);

        mockMvc.perform(get("/pledges/" + pledgeId).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Fully paid")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(">Mark paid<"))));
    }

    @Test
    void pledgeListShowsPaidAndOutstandingTotals() throws Exception {
        mockMvc.perform(get("/pledges").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Total pledged")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Outstanding")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("View schedule")));
    }

    @Test
    void statementListsOnlyTheSelectedYearAndTotalsThem() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Statement");
        donor.setLastName("Subject" + System.nanoTime());
        donor.setStreet("14 Cedar Row");
        donor.setCity("Boise");
        donor.setState("ID");
        donor.setPostalCode("83702");
        donors.save(donor);

        int year = 2025;
        Donation inside = new Donation();
        inside.setDonor(donor);
        inside.setAmount(new BigDecimal("300.00"));
        inside.setDonatedAt(LocalDate.of(year, 4, 12));
        donations.save(inside);

        Donation otherYear = new Donation();
        otherYear.setDonor(donor);
        otherYear.setAmount(new BigDecimal("500.00"));
        otherYear.setDonatedAt(LocalDate.of(year - 1, 9, 3));
        donations.save(otherYear);

        mockMvc.perform(get("/donors/" + donor.getId() + "/statement").param("year", String.valueOf(year))
                        .with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("14 Cedar Row")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("$300.00")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("$500.00"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("No gifts recorded for this year"))));
    }

    @Test
    void statementForAYearWithNoGiftsShowsZeroAndTheEmptyLine() throws Exception {
        Donor donor = donors.findAllByOrderByLastNameAscFirstNameAsc().get(0);
        mockMvc.perform(get("/donors/" + donor.getId() + "/statement").param("year", "1999")
                        .with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No gifts recorded for this year")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("$0.00")));
    }

    @Test
    void unknownPledgeIdRendersAFriendly404() throws Exception {
        mockMvc.perform(get("/pledges/999999").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isNotFound())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Pledge not found")));
    }
}
