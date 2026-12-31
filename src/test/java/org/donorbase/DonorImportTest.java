package org.donorbase;

import org.donorbase.repo.DonorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DonorImportTest {
    private static final String HEADER = "name,email,phone,company\r\n";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private DonorRepository donors;

    @Test
    void importFormAndUploadUseTheExistingSessionAndCsrfRules() throws Exception {
        mvc.perform(get("/donors/import")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/donors/import").with(user("staff")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("multipart/form-data")));
        mvc.perform(multipart("/donors/import").file("file", new byte[0]).with(user("staff")))
                .andExpect(status().isForbidden());
    }

    @Test
    void previewIsReadOnlyAndOnlyTheLatestPreviewCanBeConfirmedOnce() throws Exception {
        var session = new MockHttpSession();
        long before = donors.count();
        String csv = "\ufeff" + HEADER + "Ada Lovelace,ada.csv@example.org,00123,\"Analytical, Inc.\"\r\n"
                + "Grace Hopper,,,\r\n";
        String id = (String) mvc.perform(multipart("/donors/import").file("file", csv.getBytes(StandardCharsets.UTF_8))
                        .session(session).with(user("staff")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Analytical, Inc.")))
                .andExpect(model().attributeExists("previewId"))
                .andReturn().getModelAndView().getModel().get("previewId");
        assertThat(donors.count()).isEqualTo(before);

        confirm(new MockHttpSession(), id, 409);
        confirm(session, "stale", 409);
        assertThat(donors.count()).isEqualTo(before);
        confirm(session, id, 302);
        confirm(session, id, 409);
        assertThat(donors.count()).isEqualTo(before + 2);
        var ada = donors.search("ada.csv@example.org").get(0);
        assertThat(ada.getFirstName()).isEqualTo("Ada");
        assertThat(ada.getLastName()).isEqualTo("Lovelace");
        assertThat(ada.getPhone()).isEqualTo("00123");
        assertThat(ada.getNotes()).isEqualTo("Company: Analytical, Inc.");
    }

    private void confirm(MockHttpSession session, String id, int expected) throws Exception {
        mvc.perform(post("/donors/import/confirm").session(session).param("previewId", id)
                        .with(user("staff")).with(csrf()))
                .andExpect(status().is(expected));
    }

    @Test
    void rowErrorsPreventPartialWritesAndAreEscapedInThePreview() throws Exception {
        long before = donors.count();
        String csv = HEADER + "Good Row,,,\nOnlyName,invalid,,<script>bad()</script>\nShort Row,missing\n";
        mvc.perform(multipart("/donors/import").file("file", csv.getBytes(StandardCharsets.UTF_8))
                        .with(user("staff")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Line 3")))
                .andExpect(content().string(containsString("Last name is required")))
                .andExpect(content().string(containsString("Enter a valid email address")))
                .andExpect(content().string(containsString("Line 4")))
                .andExpect(content().string(not(containsString("<script>bad()"))))
                .andExpect(model().attributeDoesNotExist("previewId"));
        assertThat(donors.count()).isEqualTo(before);
    }

    @Test
    void replacingAPreviewWithAnInvalidUploadInvalidatesTheOldConfirmation() throws Exception {
        var session = new MockHttpSession();
        long before = donors.count();
        String csv = HEADER + "Ada Lovelace,,,\n";
        String id = (String) mvc.perform(multipart("/donors/import").file("file", csv.getBytes(StandardCharsets.UTF_8))
                        .session(session).with(user("staff")).with(csrf()))
                .andExpect(model().attributeExists("previewId"))
                .andReturn().getModelAndView().getModel().get("previewId");
        String tooMany = HEADER + "Ada Lovelace,,,\n".repeat(501);
        mvc.perform(multipart("/donors/import").file("file", tooMany.getBytes(StandardCharsets.UTF_8))
                        .session(session).with(user("staff")).with(csrf()))
                .andExpect(model().attributeExists("error"))
                .andExpect(model().attributeDoesNotExist("previewId"));
        confirm(session, id, 409);
        assertThat(donors.count()).isEqualTo(before);
    }

    @Test
    void badHeadersEmptyFilesAndBrokenQuotesCannotBeConfirmed() throws Exception {
        for (String csv : new String[]{"", HEADER, "email,name,phone,company\nA B,,,", HEADER + "\"broken"}) {
            mvc.perform(multipart("/donors/import").file("file", csv.getBytes(StandardCharsets.UTF_8))
                            .with(user("staff")).with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeExists("error"))
                    .andExpect(model().attributeDoesNotExist("previewId"));
        }
    }
}
