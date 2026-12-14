package com.example.product.repository;

import com.example.product.Product;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory product store. No database is used; data is created at startup.
 */
public class ProductRepository {

    private final Map<Integer, Product> products = new LinkedHashMap<>();

    public ProductRepository() {
        add(1, "Wireless Mouse", "Ergonomic 2.4 GHz wireless mouse", 249.90, true, "Electronics", 4.5f);
        add(2, "Mechanical Keyboard", "RGB mechanical keyboard with blue switches", 1299.00, true, "Electronics", 4.7f);
        add(3, "Noise-Cancelling Headphones", "Over-ear Bluetooth headphones with ANC", 3499.00, false, "Electronics", 4.6f);
        add(4, "Clean Architecture", "Robert C. Martin - A Craftsman's Guide to Software Structure", 650.00, true, "Books", 4.8f);
        add(5, "Designing Data-Intensive Applications", "Martin Kleppmann - reliable, scalable systems", 899.50, false, "Books", 4.9f);
        add(6, "Ceramic Coffee Mug", "350 ml stoneware coffee mug", 149.00, true, "Home", 4.2f);
        add(7, "LED Desk Lamp", "Dimmable desk lamp with USB charging port", 599.00, true, "Home", 4.4f);
        add(8, "Leather Laptop Sleeve", "14-inch genuine leather laptop sleeve", 799.00, true, "Accessories", 4.3f);
        add(9, "Phone Stand", "Adjustable aluminium phone stand", 199.00, false, "Accessories", 4.0f);
    }

    private void add(int id, String name, String description, double price,
                     boolean available, String category, float rating) {
        products.put(id, Product.newBuilder()
                .setProductId(id)
                .setName(name)
                .setDescription(description)
                .setPrice(price)
                .setAvailable(available)
                .setCategory(category)
                .setRating(rating)
                .build());
    }

    public Optional<Product> findById(int productId) {
        return Optional.ofNullable(products.get(productId));
    }

    public List<Product> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(products.values()));
    }

    public List<Product> findAvailable() {
        return products.values().stream()
                .filter(Product::getAvailable)
                .toList();
    }
}
