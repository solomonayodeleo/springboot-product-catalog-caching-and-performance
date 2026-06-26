package com.caching.db;

import com.caching.model.*;
import com.caching.repository.*;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

@Component
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public DataInitializer(CategoryRepository categoryRepository,
                           ProductRepository productRepository,
                           ReviewRepository reviewRepository,
                           UserRepository userRepository,
                           OrderRepository orderRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (categoryRepository.count() > 0) {
            System.out.println("====== DATABASE ALREADY SEEDED ======");
            return;
        }

        System.out.println("====== STARTING LARGE DATABASE SEEDING ======");
        Faker faker = new Faker();
        Random random = new Random();

        // 1. Create Categories (20 categories)
        List<Category> categories = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            categories.add(Category.builder().name(faker.commerce().department() + " " + i).build());
        }
        categoryRepository.saveAll(categories);

        // 2. Create products specifically for user's orders first (to keep the JSON requirement working)
        Category techCategory = categories.get(0);
        Product lenovo = Product.builder().name("Lenovo ThinkPad").price(45000.0).category(techCategory).build();
        Product dell = Product.builder().name("Dell XPS").price(75500.0).category(techCategory).build();
        Product samsung = Product.builder().name("Samsung S26 Ultra").price(235000.0).category(techCategory).build();
        Product pixel = Product.builder().name("Google Pixel").price(375500.0).category(techCategory).build();

        List<Product> products = new ArrayList<>(Arrays.asList(lenovo, dell, samsung, pixel));

        // 3. Generate Large Number of Products (5000 products)
        System.out.println("Generating 203000 products...");
        for (int i = 0; i < 20000; i++) {
            Product product = Product.builder()
                    .name(faker.commerce().productName() + " " + faker.color().name())
                    .price(Double.parseDouble(faker.commerce().price().replace(",", "")))
                    .category(categories.get(random.nextInt(categories.size())))
                    .build();
            products.add(product);
            
            // Save in batches to prevent memory overflow
            if (products.size() % 1000 == 0) {
                productRepository.saveAll(products);
                products.clear();
            }
        }
        if (!products.isEmpty()) {
            productRepository.saveAll(products);
            products.clear();
        }

        // Fetch all saved products back to attach reviews
        List<Product> allSavedProducts = productRepository.findAll();

        // 4. Generate Reviews (average 3 reviews per product ~ 15,000 reviews)
        System.out.println("Generating ~15000 reviews...");
        List<Review> reviews = new ArrayList<>();
        for (Product product : allSavedProducts) {
            int numReviews = 1 + random.nextInt(5);
            for (int r = 0; r < numReviews; r++) {
                reviews.add(Review.builder()
                        .content(faker.restaurant().review())
                        .rating(1 + random.nextInt(5))
                        .product(product)
                        .build());
            }
            if (reviews.size() > 5000) {
                reviewRepository.saveAll(reviews);
                reviews.clear();
            }
        }
        if (!reviews.isEmpty()) {
            reviewRepository.saveAll(reviews);
            reviews.clear();
        }

        // 5. Generate Users (1000 users)
        System.out.println("Generating 1000 users...");
        List<User> users = new ArrayList<>();
        User lolade = User.builder().username("Lolade").build();
        users.add(lolade);
        
        for (int i = 0; i < 999; i++) {
            users.add(User.builder().username(faker.name().username() + i).build());
        }
        userRepository.saveAll(users);
        
        // Refetch lolade to get ID
        lolade = userRepository.findByUsername("Lolade").orElse(lolade);

        // 6. Create Orders
        System.out.println("Generating orders...");
        List<Order> orders = new ArrayList<>();
        
        // Orders for Lolade (matching user's JSON structure exactly!)
        // Since we didn't save lenovo/dell directly to variables after re-fetching, let's find them
        Product savedLenovo = productRepository.findAll().stream().filter(p -> p.getName().equals("Lenovo ThinkPad")).findFirst().orElse(allSavedProducts.get(0));
        Product savedDell = productRepository.findAll().stream().filter(p -> p.getName().equals("Dell XPS")).findFirst().orElse(allSavedProducts.get(1));
        Product savedSamsung = productRepository.findAll().stream().filter(p -> p.getName().equals("Samsung S26 Ultra")).findFirst().orElse(allSavedProducts.get(2));
        Product savedPixel = productRepository.findAll().stream().filter(p -> p.getName().equals("Google Pixel")).findFirst().orElse(allSavedProducts.get(3));

        Order order1 = Order.builder()
                .orderStatus("Delivered")
                .user(lolade)
                .products(Arrays.asList(savedLenovo, savedDell))
                .build();

        Order order2 = Order.builder()
                .orderStatus("Delivered")
                .user(lolade)
                .products(Arrays.asList(savedSamsung, savedPixel))
                .build();
        
        orders.add(order1);
        orders.add(order2);

        // Generate 2000 extra orders for random users
        String[] statuses = {"Processing", "Shipped", "Delivered", "Cancelled"};
        List<User> allSavedUsers = userRepository.findAll();
        
        for (int i = 0; i < 2000; i++) {
            User randomUser = allSavedUsers.get(random.nextInt(allSavedUsers.size()));
            List<Product> orderProducts = new ArrayList<>();
            int numItems = 1 + random.nextInt(4);
            for (int p = 0; p < numItems; p++) {
                orderProducts.add(allSavedProducts.get(random.nextInt(allSavedProducts.size())));
            }
            
            orders.add(Order.builder()
                    .orderStatus(statuses[random.nextInt(statuses.length)])
                    .user(randomUser)
                    .products(orderProducts)
                    .build());
                    
            if (orders.size() > 500) {
                orderRepository.saveAll(orders);
                orders.clear();
            }
        }
        if (!orders.isEmpty()) {
            orderRepository.saveAll(orders);
            orders.clear();
        }

        System.out.println("====== DATABASE SEEDING COMPLETED ======");
        System.out.println("Seeded ~20 Categories, 5000 Products, ~15000 Reviews, 1000 Users, and ~2000 Orders.");
        System.out.println("Lolade has 2 orders matching the JSON requirement.");
        System.out.println("========================================");
    }
}
