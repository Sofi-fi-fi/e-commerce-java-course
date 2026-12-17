package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.exception.OrderNotFoundException;
import com.cosmocats.intergalacticmarket.exception.OrderedProductNotFoundException;
import com.cosmocats.intergalacticmarket.mapper.OrderMapperImpl;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.OrderLine;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.service.OrderService;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(OrderMapperImpl.class)
@DisplayName("OrderController: HTTP contract and request validation")
class OrderControllerTest {

    private static final String ORDERS_URL = "/api/v1/orders";
    private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Order ORDER = new Order(ORDER_ID, OrderStatus.NEW, Instant.parse("2026-12-01T10:00:00Z"),
            List.of(new OrderItem(PRODUCT_ID, 2, new BigDecimal("10.50"))));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    void shouldCreateOrderAndReturnLocation() throws Exception {
        when(orderService.createOrder(List.of(new OrderLine(PRODUCT_ID, 2)))).thenReturn(ORDER);

        mockMvc.perform(post(ORDERS_URL).contentType(APPLICATION_JSON).content(orderJson("\"" + PRODUCT_ID + "\"", "2")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(ORDERS_URL + "/" + ORDER_ID)))
                .andExpect(jsonPath("$.id").value(ORDER_ID.toString()))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-01T10:00:00Z"))
                .andExpect(jsonPath("$.items[0].productId").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].priceAtPurchase").value(10.5))
                .andExpect(jsonPath("$.items[0].subtotal").value(21.0))
                .andExpect(jsonPath("$.total").value(21.0));
    }

    @Test
    void shouldReturnOrderById() throws Exception {
        when(orderService.getOrderById(ORDER_ID)).thenReturn(ORDER);

        mockMvc.perform(get(ORDERS_URL + "/{id}", ORDER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ORDER_ID.toString()));
    }

    @Test
    void shouldReturn404WhenOrderDoesNotExist() throws Exception {
        when(orderService.getOrderById(ORDER_ID)).thenThrow(new OrderNotFoundException(ORDER_ID));

        mockMvc.perform(get(ORDERS_URL + "/{id}", ORDER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Order not found"));
    }

    @Test
    void shouldReturn400WhenOrderedProductDoesNotExist() throws Exception {
        when(orderService.createOrder(List.of(new OrderLine(PRODUCT_ID, 2))))
                .thenThrow(new OrderedProductNotFoundException(PRODUCT_ID));

        mockMvc.perform(post(ORDERS_URL).contentType(APPLICATION_JSON).content(orderJson("\"" + PRODUCT_ID + "\"", "2")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Ordered product not found"));
    }

    @Test
    void shouldReturn409WhenProductIsDeletedWhileOrderIsCreated() throws Exception {
        ConstraintViolationException violation =
                new ConstraintViolationException("violation", new SQLException(), "fk_order_item_product");
        when(orderService.createOrder(List.of(new OrderLine(PRODUCT_ID, 2))))
                .thenThrow(new DataIntegrityViolationException("violation", violation));

        mockMvc.perform(post(ORDERS_URL).contentType(APPLICATION_JSON).content(orderJson("\"" + PRODUCT_ID + "\"", "2")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Product is used in orders or no longer exists"));
    }

    static Stream<Arguments> invalidOrderRequests() {
        String productId = "\"" + PRODUCT_ID + "\"";
        return Stream.of(
                Arguments.of("items are missing", "{}", "items"),
                Arguments.of("items are empty", "{\"items\": []}", "items"),
                Arguments.of("productId is missing", orderJson("null", "1"), "items[0].productId"),
                Arguments.of("quantity is missing", orderJson(productId, "null"), "items[0].quantity"),
                Arguments.of("quantity is zero", orderJson(productId, "0"), "items[0].quantity"),
                Arguments.of("quantity is above maximum", orderJson(productId, "1001"), "items[0].quantity")
        );
    }

    @ParameterizedTest(name = "POST returns 400 when {0}")
    @MethodSource("invalidOrderRequests")
    void shouldRejectInvalidOrder(String scenario, String body, String invalidField) throws Exception {
        mockMvc.perform(post(ORDERS_URL).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem(invalidField)));

        verifyNoInteractions(orderService);
    }

    private static String orderJson(String productId, String quantity) {
        return """
                {"items": [{"productId": %s, "quantity": %s}]}
                """.formatted(productId, quantity);
    }
}
