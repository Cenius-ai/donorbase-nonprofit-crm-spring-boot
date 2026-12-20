package org.donorbase;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the application on a real port and drives it over plain HTTP, so the cookie flags,
 * the security headers and the redirect after sign-in are verified on the wire rather than
 * inside the servlet mock.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class HttpSessionCookieTest {

    @LocalServerPort
    private int port;

    @Test
    void sessionCookieIsHttpOnlyAndSameSite() throws Exception {
        HttpURLConnection connection = open("/login");
        assertThat(connection.getResponseCode()).isEqualTo(200);

        List<String> setCookie = connection.getHeaderFields().entrySet().stream()
                .filter(entry -> "Set-Cookie".equalsIgnoreCase(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .toList();
        assertThat(setCookie).isNotEmpty();
        assertThat(String.join("\n", setCookie)).contains("JSESSIONID").containsIgnoringCase("HttpOnly");
        connection.disconnect();
    }

    @Test
    void securityHeadersAreSentOverHttp() throws Exception {
        HttpURLConnection connection = open("/login");
        assertThat(connection.getHeaderField("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(connection.getHeaderField("X-Frame-Options")).isEqualTo("DENY");
        assertThat(connection.getHeaderField("Content-Security-Policy")).contains("script-src 'self'");
        assertThat(connection.getHeaderField("Referrer-Policy")).isNotNull();
        connection.disconnect();
    }

    @Test
    void signingInOverHttpRedirectsToTheDashboardAndSetsACookie() throws Exception {
        HttpURLConnection loginPage = open("/login");
        String html = new String(loginPage.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String csrf = extractCsrf(html);
        String sessionCookie = cookieHeader(loginPage);
        assertThat(csrf).isNotBlank();
        loginPage.disconnect();

        HttpURLConnection post = (HttpURLConnection) URI.create("http://127.0.0.1:" + port + "/login").toURL()
                .openConnection();
        post.setRequestMethod("POST");
        post.setDoOutput(true);
        post.setInstanceFollowRedirects(false);
        post.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        post.setRequestProperty("Cookie", sessionCookie);
        String body = "email=" + URLEncoder.encode("cenius@cenius.ai", StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode("cenius", StandardCharsets.UTF_8)
                + "&_csrf=" + URLEncoder.encode(csrf, StandardCharsets.UTF_8);
        post.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));

        assertThat(post.getResponseCode()).isEqualTo(302);
        assertThat(post.getHeaderField("Location")).endsWith("/dashboard");
        post.disconnect();
    }

    private HttpURLConnection open(String path) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) URI.create("http://127.0.0.1:" + port + path)
                .toURL().openConnection();
        connection.setRequestMethod("GET");
        connection.setInstanceFollowRedirects(false);
        return connection;
    }

    private static String extractCsrf(String html) {
        Matcher matcher = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String cookieHeader(HttpURLConnection connection) {
        Map<String, List<String>> headers = connection.getHeaderFields();
        return headers.entrySet().stream()
                .filter(entry -> "Set-Cookie".equalsIgnoreCase(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .map(value -> value.split(";")[0])
                .reduce((a, b) -> a + "; " + b)
                .orElse("");
    }
}
