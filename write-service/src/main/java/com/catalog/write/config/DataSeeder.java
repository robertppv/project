package com.catalog.write.config;

import com.catalog.write.domain.Category;
import com.catalog.write.repository.CategoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds an initial set of categories on startup if the table is empty.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CategoryRepository categoryRepository;

    public DataSeeder(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            return;
        }
        List<Category> seed = List.of(
                new Category("Electronics", "Phones, laptops, cameras and other electronic devices"),
                new Category("Clothing", "Apparel, shoes and fashion accessories"),
                new Category("Home & Kitchen", "Furniture, appliances and kitchenware"),
                new Category("Books", "Printed and digital books"),
                new Category("Sports & Outdoors", "Sporting goods and outdoor equipment"),
                new Category("Toys & Games", "Toys, board games and hobby items"),
                new Category("Food & Beverages", "Groceries, drinks and packaged food")
        );
        categoryRepository.saveAll(seed);
        log.info("Seeded {} initial categories", seed.size());
    }
}
