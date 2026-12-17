package org.ecom.productcatalog.model;

import org.ecom.productcatalog.Product;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductCategoryEntityTest {

    @Test
    void productAllArgsConstructorPopulatesEveryField() {
        Category c = new Category(1L, "Books", null);
        Product p = new Product(7L, "Novel", "A story", "http://img/n.png", 12.5, c);

        assertEquals(7L, p.getId());
        assertEquals("Novel", p.getName());
        assertEquals("A story", p.getDescription());
        assertEquals("http://img/n.png", p.getImageUrl());
        assertEquals(12.5, p.getPrice(), 0.0001);
        assertSame(c, p.getCategory());
    }

    @Test
    void productDefaultConstructorHasEmptyState() {
        Product p = new Product();

        assertNull(p.getId());
        assertNull(p.getName());
        assertNull(p.getDescription());
        assertNull(p.getImageUrl());
        assertEquals(0.0, p.getPrice(), 0.0);
        assertNull(p.getCategory());
    }

    @Test
    void productSettersRoundTripAndOverwrite() {
        Product p = new Product();
        Category c = new Category();
        p.setId(3L);
        p.setName("Lamp");
        p.setDescription("Desk lamp");
        p.setImageUrl("lamp.png");
        p.setPrice(19.99);
        p.setCategory(c);

        assertEquals(3L, p.getId());
        assertEquals("Lamp", p.getName());
        assertEquals("Desk lamp", p.getDescription());
        assertEquals("lamp.png", p.getImageUrl());
        assertEquals(19.99, p.getPrice(), 0.0001);
        assertSame(c, p.getCategory());

        p.setName("Lamp 2");
        p.setPrice(0);
        p.setCategory(null);
        assertEquals("Lamp 2", p.getName());
        assertEquals(0.0, p.getPrice(), 0.0);
        assertNull(p.getCategory());
    }

    @Test
    void categoryAllArgsConstructorPopulatesEveryField() {
        List<Product> products = new ArrayList<>();
        Category c = new Category(2L, "Toys", products);

        assertEquals(2L, c.getId());
        assertEquals("Toys", c.getName());
        assertSame(products, c.getProducts());
    }

    @Test
    void categoryDefaultConstructorHasEmptyState() {
        Category c = new Category();

        assertNull(c.getId());
        assertNull(c.getName());
        assertNull(c.getProducts());
    }

    @Test
    void categorySettersRoundTrip() {
        Category c = new Category();
        List<Product> products = List.of(new Product());
        c.setId(9L);
        c.setName("Garden");
        c.setProducts(products);

        assertEquals(9L, c.getId());
        assertEquals("Garden", c.getName());
        assertEquals(1, c.getProducts().size());
        assertSame(products.get(0), c.getProducts().get(0));
    }

    @Test
    void productAndCategoryRelationshipCanBeLinkedBothWays() {
        Category c = new Category(1L, "Books", new ArrayList<>());
        Product p = new Product(1L, "Novel", "d", "i", 5.0, c);
        c.getProducts().add(p);

        assertSame(c, p.getCategory());
        assertEquals(1, c.getProducts().size());
        assertSame(p, c.getProducts().get(0));
        assertEquals("Books", c.getProducts().get(0).getCategory().getName());
    }
}
