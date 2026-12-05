package kz.aitu.orders.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductApiTest {
    @LocalServerPort
    private int port;

    private HttpClient client;

    @BeforeEach
    void createClient() {
        client = HttpClient.newHttpClient();
    }

    @Test
    void listsSeededProductsWithStablePagination() throws Exception {
        HttpResponse<String> response = get("/api/v1/products?query=mouse&page=0&size=5");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("Nimbus Wireless Mouse")
                .contains("\"totalElements\":1")
                .contains("\"page\":0");
    }

    @Test
    void returnsAProblemDetailForMissingProducts() throws Exception {
        HttpResponse<String> response = get("/api/v1/products/99999999-0000-0000-0000-000000000000");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body())
                .contains("RESOURCE_NOT_FOUND")
                .contains("Product not found");
    }

    @Test
    void exposesAReadinessEndpointWithoutAuthentication() throws Exception {
        HttpResponse<String> response = get("/actuator/health/readiness");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("UP");
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}

