package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.PostgresTestConfiguration;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.CategoryJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderItemJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import com.cosmocats.intergalacticmarket.service.OrderService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@DisplayName("Order API: controller -> service -> repository -> PostgreSQL")
class OrderApiIT {

    private static final String ORDERS_URL = "/api/v1/orders";
    private static final String POPULAR_PRODUCTS_URL = "/api/v1/reports/popular-products";
    private static final String PRODUCT_URL = "/api/v1/products/{id}";
    private static final UUID FOOD_ID = UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01");
    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-00000000dead");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderJpaRepository orderJpaRepository;

    @Autowired
    private OrderItemJpaRepository orderItemJpaRepository;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private CategoryJpaRepository categoryJpaRepository;

    @BeforeEach
    void resetCatalog() {
        deleteOrders();
        productJpaRepository.deleteAllInBatch();
        categoryJpaRepository.deleteAllInBatch();
        CategoryEntity food = categoryJpaRepository.save(new CategoryEntity(FOOD_ID, "Food"));
        productJpaRepository.save(new ProductEntity(PRODUCT_ID, "Star Food", new BigDecimal("10.50"), food));
    }

    @AfterEach
    void deleteOrders() {
        orderItemJpaRepository.deleteAllInBatch();
        orderJpaRepository.deleteAllInBatch();
    }

    @Test
    void shouldCreateAndReturnOrder() throws Exception {
        UUID orderId = createOrder(PRODUCT_ID, 2);

        mockMvc.perform(get(ORDERS_URL + "/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].productId").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.total").value(21.0));
    }

    @Test
    void shouldKeepPriceAtPurchaseWhenProductPriceChanges() throws Exception {
        UUID orderId = createOrder(PRODUCT_ID, 1);

        mockMvc.perform(put(PRODUCT_URL, PRODUCT_ID).contentType(APPLICATION_JSON).content("""
                        {"name": "Star Food", "price": 99.99, "categoryId": "%s"}
                        """.formatted(FOOD_ID)))
                .andExpect(status().isOk());

        mockMvc.perform(get(ORDERS_URL + "/{id}", orderId))
                .andExpect(jsonPath("$.items[0].priceAtPurchase").value(10.5))
                .andExpect(jsonPath("$.total").value(10.5));
    }

    @Test
    void shouldNotSaveOrderWhenOneOfProductsDoesNotExist() throws Exception {
        mockMvc.perform(post(ORDERS_URL).contentType(APPLICATION_JSON).content("""
                        {"items": [{"productId": "%s", "quantity": 1}, {"productId": "%s", "quantity": 1}]}
                        """.formatted(PRODUCT_ID, UNKNOWN_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Ordered product not found"));

        assertThat(orderJpaRepository.count()).isZero();
        assertThat(orderItemJpaRepository.count()).isZero();
    }

    @Test
    void shouldReturn404WhenOrderDoesNotExist() throws Exception {
        mockMvc.perform(get(ORDERS_URL + "/{id}", UNKNOWN_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn409WhenDeletingOrderedProduct() throws Exception {
        createOrder(PRODUCT_ID, 1);

        mockMvc.perform(delete(PRODUCT_URL, PRODUCT_ID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Product cannot be deleted because it has been ordered"));

        assertThat(productJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldChangeStatusAndDeleteOrderThroughService() throws Exception {
        UUID orderId = createOrder(PRODUCT_ID, 1);

        orderService.changeOrderStatus(orderId, OrderStatus.PAID);
        assertThat(orderService.getOrderById(orderId).getStatus()).isEqualTo(OrderStatus.PAID);

        orderService.deleteOrderById(orderId);
        assertThat(orderJpaRepository.count()).isZero();
    }

    @Test
    void shouldCountOrdersInPopularProductsReportUntilTheyAreCancelled() throws Exception {
        createOrder(PRODUCT_ID, 2);
        UUID cancelledOrderId = createOrder(PRODUCT_ID, 3);

        mockMvc.perform(get(POPULAR_PRODUCTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Star Food"))
                .andExpect(jsonPath("$[0].totalQuantity").value(5));

        orderService.changeOrderStatus(cancelledOrderId, OrderStatus.CANCELLED);

        mockMvc.perform(get(POPULAR_PRODUCTS_URL))
                .andExpect(jsonPath("$[0].totalQuantity").value(2));
    }

    private UUID createOrder(UUID productId, int quantity) throws Exception {
        MvcResult created = mockMvc.perform(post(ORDERS_URL).contentType(APPLICATION_JSON).content("""
                        {"items": [{"productId": "%s", "quantity": %d}]}
                        """.formatted(productId, quantity)))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(JsonPath.read(created.getResponse().getContentAsString(), "$.id"));
    }
}
