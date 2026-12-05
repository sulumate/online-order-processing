package kz.aitu.orders.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthApiTest {
    private static final Pattern TOKEN = Pattern.compile("\\\"accessToken\\\":\\\"([^\\\"]+)\\\"");

    @LocalServerPort
    private int port;

    private HttpClient client;

    @BeforeEach
    void createClient() {
        client = HttpClient.newHttpClient();
    }

    @Test
    void registersAUserAndUsesTheReturnedToken() throws Exception {
        String email = "new-" + UUID.randomUUID() + "@example.com";
        HttpResponse<String> registration = post(
                "/api/v1/auth/register",
                "{\"email\":\"" + email + "\",\"displayName\":\"New Student\",\"password\":\"secure123\"}",
                null);

        assertThat(registration.statusCode()).isEqualTo(201);
        assertThat(registration.body()).contains(email).contains("CUSTOMER");

        HttpResponse<String> profile = get("/api/v1/auth/me", token(registration.body()));
        assertThat(profile.statusCode()).isEqualTo(200);
        assertThat(profile.body()).contains("New Student").contains(email);
    }

    @Test
    void rejectsInvalidCredentialsWithoutLeakingWhichFieldFailed() throws Exception {
        HttpResponse<String> response = post(
                "/api/v1/auth/login",
                "{\"email\":\"student@orderflow.dev\",\"password\":\"wrong-password\"}",
                null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("INVALID_CREDENTIALS").doesNotContain("student@orderflow.dev");
    }

    @Test
    void enforcesAdminRoleForCatalogWrites() throws Exception {
        HttpResponse<String> customerLogin = post(
                "/api/v1/auth/login",
                "{\"email\":\"student@orderflow.dev\",\"password\":\"student123\"}",
                null);
        HttpResponse<String> forbidden = post(
                "/api/v1/admin/products",
                productJson("ROLE-TEST-CUSTOMER"),
                token(customerLogin.body()));
        assertThat(forbidden.statusCode()).isEqualTo(403);

        HttpResponse<String> adminLogin = post(
                "/api/v1/auth/login",
                "{\"email\":\"admin@orderflow.dev\",\"password\":\"admin12345\"}",
                null);
        HttpResponse<String> created = post(
                "/api/v1/admin/products",
                productJson("ROLE-TEST-ADMIN-" + UUID.randomUUID().toString().substring(0, 8)),
                token(adminLogin.body()));
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("Role-protected test product");
    }

    @Test
    void requiresATokenForTheCurrentUserEndpoint() throws Exception {
        HttpResponse<String> response = get("/api/v1/auth/me", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("AUTHENTICATION_REQUIRED");
    }

    @Test
    void acceptsLocalFrontendPreflightFromLoopbackHostnames() throws Exception {
        for (String origin : java.util.List.of("http://localhost:5173", "http://127.0.0.1:5173")) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:" + port + "/api/v1/auth/login"))
                    .header("Origin", origin)
                    .header("Access-Control-Request-Method", "POST")
                    .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).contains(origin);
        }
    }

    private String productJson(String sku) {
        return "{\"sku\":\"" + sku + "\",\"name\":\"Role-protected test product\","
                + "\"description\":\"Created through an authenticated admin request.\","
                + "\"price\":12500.00,\"stock\":3}";
    }

    private String token(String body) {
        Matcher matcher = TOKEN.matcher(body);
        assertThat(matcher.find()).as("response contains an access token").isTrue();
        return matcher.group(1);
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET();
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}

