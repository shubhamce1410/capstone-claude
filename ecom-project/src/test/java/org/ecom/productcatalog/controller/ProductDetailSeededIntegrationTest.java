package org.ecom.productcatalog.controller;

import org.ecom.productcatalog.Product;
import org.ecom.productcatalog.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.isA;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AC-1 / AC-6 across the whole DataSeeder dataset: every seeded product must be retrievable by id
 * and carry the fields ProductDetail.jsx reads, with a single-object body (FR-1) and numeric price.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ProductDetailSeededIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void everySeededProductIsRetrievableWithFrontEndFields() throws Exception {
        List<Product> all = productRepository.findAll();
        assertFalse(all.isEmpty(), "seed data expected");
        for (Product p : all) {
            mvc.perform(get("/api/products/{id}", p.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isMap())
                    .andExpect(jsonPath("$.id").value(p.getId()))
                    .andExpect(jsonPath("$.name").value(p.getName()))
                    .andExpect(jsonPath("$.name", not(emptyOrNullString())))
                    .andExpect(jsonPath("$.description").value(p.getDescription()))
                    .andExpect(jsonPath("$.price", isA(Number.class)))
                    .andExpect(jsonPath("$.price").value(p.getPrice()))
                    .andExpect(jsonPath("$.imageUrl").value(p.getImageUrl()))
                    .andExpect(jsonPath("$.category.name").value(p.getCategory().getName()));
        }
    }
}
