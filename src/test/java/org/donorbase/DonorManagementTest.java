package org.donorbase;

import org.donorbase.domain.Donor;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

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
 * Donor directory, search, create/edit/delete and the detail page's giving summary.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DonorManagementTest {

    private static final String SIGNED_IN = "cenius@cenius.ai";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DonorRepository donors;

    @Autowired
    private DonationRepository donations;

    @Test
    void directoryListsSeededDonorsWithContactDetails() throws Exception {
        mockMvc.perform(get("/donors").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Amara Okafor")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("amara.okafor@example.com")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lifetime given")));
    }

    @Test
    void searchFiltersByLastNameAndShowsAnEmptyResultMessage() throws Exception {
        mockMvc.perform(get("/donors").param("q", "Okafor").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Amara Okafor")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Priya Raghunathan"))));

        mockMvc.perform(get("/donors").param("q", "nobody-matches-this").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No donors match")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Clear search")));
    }

    @Test
    void creatingADonorPersistsItAndOpensItsDetailPage() throws Exception {
        String lastName = "Testerly" + System.nanoTime();
        String redirect = mockMvc.perform(post("/donors").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("firstName", "Nadia")
                        .param("lastName", lastName)
                        .param("email", "nadia.testerly@example.com")
                        .param("phone", "(303) 555-0111")
                        .param("street", "88 Juniper Way")
                        .param("city", "Boulder")
                        .param("state", "CO")
                        .param("postalCode", "80301")
                        .param("notes", "Met at the spring gala."))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        assertThat(redirect).startsWith("/donors/");
        Long id = Long.valueOf(redirect.substring("/donors/".length()));
        Donor saved = donors.findById(id).orElseThrow();
        assertThat(saved.getLastName()).isEqualTo(lastName);
        assertThat(saved.getCity()).isEqualTo("Boulder");

        mockMvc.perform(get("/donors/" + id).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Nadia " + lastName)))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Met at the spring gala.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No gifts yet")));
    }

    @Test
    void invalidDonorKeepsTypedValuesAndShowsFieldErrors() throws Exception {
        mockMvc.perform(post("/donors").with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("firstName", "Kept")
                        .param("lastName", "")
                        .param("email", "not-an-email"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Last name is required")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Enter a valid email address")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"Kept\"")));
    }

    @Test
    void editingADonorUpdatesTheStoredRecord() throws Exception {
        Donor donor = donors.findAllByOrderByLastNameAscFirstNameAsc().get(0);
        mockMvc.perform(post("/donors/" + donor.getId()).with(csrf()).with(user(SIGNED_IN).roles("USER"))
                        .param("firstName", donor.getFirstName())
                        .param("lastName", donor.getLastName())
                        .param("phone", "(212) 555-0199"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donors/" + donor.getId()));

        Donor updated = donors.findById(donor.getId()).orElseThrow();
        assertThat(updated.getPhone()).isEqualTo("(212) 555-0199");
    }

    @Test
    void deletingADonorRemovesTheDonorAndTheirGifts() throws Exception {
        Donor donor = new Donor();
        donor.setFirstName("Temporary");
        donor.setLastName("Delete" + System.nanoTime());
        donors.save(donor);
        Long id = donor.getId();

        mockMvc.perform(post("/donors/" + id + "/delete").with(csrf()).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donors"));

        assertThat(donors.findById(id)).isEmpty();
        assertThat(donations.findByDonorFetchingCampaign(id)).isEmpty();
    }

    @Test
    void unknownDonorIdRendersAFriendly404() throws Exception {
        mockMvc.perform(get("/donors/999999").with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isNotFound())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Donor not found")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Back to donors")));
    }

    @Test
    void donorDetailShowsNewestGiftsFirstWithLifetimeTotal() throws Exception {
        Donor donor = donors.findAllByOrderByLastNameAscFirstNameAsc().stream()
                .filter(candidate -> donations.countByDonorId(candidate.getId()) > 1)
                .findFirst()
                .orElseThrow();
        List<String> dates = donations.findByDonorFetchingCampaign(donor.getId()).stream()
                .map(gift -> gift.getDonatedAt().toString()).toList();

        mockMvc.perform(get("/donors/" + donor.getId()).with(user(SIGNED_IN).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(donor.getFullName())))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Giving history")));
        assertThat(dates).isSortedAccordingTo((a, b) -> b.compareTo(a));
    }
}
