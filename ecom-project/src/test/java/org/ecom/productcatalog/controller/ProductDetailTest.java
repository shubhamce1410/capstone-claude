package org.ecom.productcatalog.controller;

import org.ecom.productcatalog.Product;
import org.ecom.productcatalog.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /api/products/{id} (EPMCDMETST-78847) plus regression checks for neighbouring routes,
 * run against the DataSeeder dataset (read-only, no test-owned data).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ProductDetailTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductRepository productRepository;

    private Product firstSeeded() {
        Product p = productRepository.findAll().stream()
                .min((a, b) -> Long.compare(a.getId(), b.getId())).orElseThrow();
        assertFalse(p.getName() == null);
        return p;
    }

    // ---- T-4: detail endpoint ----

    @Test
    void existingIdReturns200WithFieldsUsedByFrontEnd() throws Exception {
        Product p = firstSeeded();
        mvc.perform(get("/api/products/{id}", p.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(p.getId()))
                .andExpect(jsonPath("$.name").value(p.getName()))
                .andExpect(jsonPath("$.description").exists())
                .andExpect(jsonPath("$.price").exists())
                .andExpect(jsonPath("$.imageUrl").exists())
                .andExpect(jsonPath("$.category.name").exists());
    }

    // Error bodies are not rendered by MockMvc (no /error dispatch); the JSON body is
    // asserted against a real server in ProductDetailErrorBodyTest.
    @Test
    void unknownIdReturns404() throws Exception {
        mvc.perform(get("/api/products/999999"))
                .andExpect(status().isNotFound())
                .andExpect(result -> assertEquals("Product not found", result.getResponse().getErrorMessage()));
    }

    @Test
    void zeroIdReturns404() throws Exception {
        mvc.perform(get("/api/products/0")).andExpect(status().isNotFound());
    }

    @Test
    void negativeIdReturns404() throws Exception {
        mvc.perform(get("/api/products/-1")).andExpect(status().isNotFound());
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mvc.perform(get("/api/products/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void decimalIdReturns400() throws Exception {
        mvc.perform(get("/api/products/1.5")).andExpect(status().isBadRequest());
    }

    @Test
    void longOverflowIdReturns400() throws Exception {
        mvc.perform(get("/api/products/99999999999999999999")).andExpect(status().isBadRequest());
    }

    // ---- T-5: regression ----

    @Test
    void listEndpointStillPaged() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void categoryPathNotCapturedByIdMapping() throws Exception {
        Product p = firstSeeded();
        mvc.perform(get("/api/products/category/{id}", p.getCategory().getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].category.id").value(p.getCategory().getId()));
    }

    @Test
    void categoriesEndpointStillWorks() throws Exception {
        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", not(hasSize(0))));
    }

    @Test
    void categoryWithNonNumericIdReturns400() throws Exception {
        mvc.perform(get("/api/products/category/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void categoryWithoutIdIsPinnedAs400() throws Exception {
        // "category" is now matched by /{id} and fails Long conversion (D-3).
        mvc.perform(get("/api/products/category"))
                .andExpect(status().isBadRequest());
    }

    // ---- T-6: lenient Long parsing (D-2) ----

    @Test
    void plusPrefixedIdParsesAsLong() throws Exception {
        Product p = firstSeeded();
        mvc.perform(get("/api/products/+" + p.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(p.getId()));
    }

    @Test
    void leadingZerosIdParsesAsLong() throws Exception {
        Product p = firstSeeded();
        mvc.perform(get("/api/products/00" + p.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(p.getId()));
    }
}
