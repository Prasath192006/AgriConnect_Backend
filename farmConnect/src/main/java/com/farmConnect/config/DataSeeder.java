package com.farmConnect.config;

import com.farmConnect.model.Category;
import com.farmConnect.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner initDatabase(CategoryRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.saveAll(Arrays.asList(
                        new Category(null, "Vegetables"),
                        new Category(null, "Fruits"),
                        new Category(null, "Grains"),
                        new Category(null, "Dairy"),
                        new Category(null, "Others")));
            }
        };
    }
}
