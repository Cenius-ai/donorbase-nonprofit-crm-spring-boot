package org.donorbase;

import org.donorbase.domain.User;
import org.donorbase.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The authentication contract: the seeded demo account signs in through the real form-login
 * flow, protected pages are gated, and sign-up validates and hashes the password.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void loginPageShowsTheDemoCredential() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("cenius@cenius.ai / cenius")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"demo-hint\"")));
    }

    @Test
    void demoUserIsSeededWithABcryptHash() {
        User demo = users.findByEmailIgnoreCase("cenius@cenius.ai").orElseThrow();
        assertThat(demo.getPasswordHash()).startsWith("$2");
        assertThat(demo.getPasswordHash()).doesNotContain("cenius");
        assertThat(passwordEncoder.matches("cenius", demo.getPasswordHash())).isTrue();
    }

    @Test
    void demoCredentialSignsInAndLandsOnTheDashboard() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email").user("cenius@cenius.ai").password("cenius"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void wrongPasswordIsRejectedWithOneGenericMessage() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email").user("cenius@cenius.ai").password("not-the-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        mockMvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Email or password is incorrect.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("password is incorrect for"))));
    }

    @Test
    void signedOutVisitorIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/donors"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("/login")));
    }

    @Test
    void signOutEndsTheSession() throws Exception {
        mockMvc.perform(logout("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?loggedOut"));
    }

    @Test
    void registrationRejectsAnInvalidEmailAndShortPassword() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("displayName", "Robin Fields")
                        .param("email", "not-an-email")
                        .param("password", "short")
                        .param("confirmPassword", "short"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Enter a valid email address")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Use at least 8 characters")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Robin Fields")));
    }

    @Test
    void registrationRejectsMismatchedPasswords() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("displayName", "Robin Fields")
                        .param("email", "robin.mismatch@example.com")
                        .param("password", "longenough1")
                        .param("confirmPassword", "longenough2"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("The two passwords do not match")));
    }

    @Test
    void registrationCreatesAUserWithAHashedPasswordAndSignsThemIn() throws Exception {
        String email = "new.operator." + System.nanoTime() + "@example.com";
        mockMvc.perform(post("/register").with(csrf())
                        .param("displayName", "Robin Fields")
                        .param("email", email)
                        .param("password", "longenough1")
                        .param("confirmPassword", "longenough1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        User created = users.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(created.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("longenough1", created.getPasswordHash())).isTrue();
    }

    @Test
    void registrationRejectsADuplicateEmail() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("displayName", "Casey Duplicate")
                        .param("email", "cenius@cenius.ai")
                        .param("password", "longenough1")
                        .param("confirmPassword", "longenough1"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("already exists")));
    }

    @Test
    void securityHeadersArePresentOnEveryResponse() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("script-src 'self'")));
    }
}
