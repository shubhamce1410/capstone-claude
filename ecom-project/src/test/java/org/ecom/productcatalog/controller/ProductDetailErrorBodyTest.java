package org.ecom.productcatalog.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Asserts Spring's standard error JSON (status, error, path; message deliberately not asserted, D-1)
 * for GET /api/products/{id} over a real HTTP server, because MockMvc does not render /error bodies.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ProductDetailErrorBodyTest {

    @LocalServerPort
    private int port;

    private final ObjectMapper mapper = new ObjectMapper();

    private void assertError(String id, int status, String error) throws Exception {
        String path = "/api/products/" + id;
        HttpResponse<String> r = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(status, r.statusCode());
        JsonNode j = mapper.readTree(r.body());
        assertEquals(status, j.get("status").asInt());
        assertEquals(error, j.get("error").asText());
        assertEquals(path, j.get("path").asText());
        assertFalse(j.has("trace"));
        assertFalse(r.body().contains("org.springframework"));
        assertFalse(r.body().contains("Exception"));
        assertTrue(j.has("timestamp"));
    }

    @Test
    void unknownIdIs404() throws Exception { assertError("999999", 404, "Not Found"); }

    @Test
    void zeroIdIs404() throws Exception { assertError("0", 404, "Not Found"); }

    @Test
    void negativeIdIs404() throws Exception { assertError("-1", 404, "Not Found"); }

    @Test
    void nonNumericIdIs400() throws Exception { assertError("abc", 400, "Bad Request"); }

    @Test
    void decimalIdIs400() throws Exception { assertError("1.5", 400, "Bad Request"); }

    @Test
    void overflowIdIs400() throws Exception { assertError("99999999999999999999", 400, "Bad Request"); }
}
