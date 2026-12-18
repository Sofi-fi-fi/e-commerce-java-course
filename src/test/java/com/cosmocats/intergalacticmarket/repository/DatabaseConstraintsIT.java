package com.cosmocats.intergalacticmarket.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RepositoryTest
@DisplayName("Database constraints and indexes")
class DatabaseConstraintsIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long categoryId;

    @BeforeEach
    void insertCategory() {
        categoryId = jdbcTemplate.queryForObject("""
                insert into category (id, reference, name)
                values (nextval('category_seq'), gen_random_uuid(), 'Constraint test') returning id
                """, Long.class);
    }

    @Test
    void shouldRejectNonPositivePrice() {
        assertThatThrownBy(() -> insertProduct(BigDecimal.ZERO))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("chk_product_price");
    }

    @Test
    void shouldRejectUnknownOrderStatus() {
        assertThatThrownBy(() -> insertOrder("LOST"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("chk_orders_status");
    }

    @Test
    void shouldRejectNonPositiveQuantity() {
        Long productId = insertProduct(BigDecimal.TEN);
        Long orderId = insertOrder("NEW");

        assertThatThrownBy(() -> insertOrderItem(orderId, productId, 0))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("chk_order_item_quantity");
    }

    @Test
    void shouldRejectSameProductTwiceInOneOrder() {
        Long productId = insertProduct(BigDecimal.TEN);
        Long orderId = insertOrder("NEW");
        insertOrderItem(orderId, productId, 1);

        assertThatThrownBy(() -> insertOrderItem(orderId, productId, 2))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_order_item_order_product");
    }

    @Test
    void shouldRejectSameCosmoCatNameTwice() {
        insertCosmoCat("Twin Star");

        assertThatThrownBy(() -> insertCosmoCat("Twin Star"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_cosmo_cat_name");
    }

    @Test
    void shouldHaveIndexesForSearchAndForeignKeys() {
        assertThat(jdbcTemplate.queryForList(
                "select indexname from pg_indexes where schemaname = 'public'", String.class))
                .contains("idx_product_name", "uq_product_category_name", "idx_order_item_product_id", "uq_order_item_order_product")
                .doesNotContain("idx_product_category_id");
    }

    private Long insertProduct(BigDecimal price) {
        return jdbcTemplate.queryForObject("""
                insert into product (id, reference, name, price, category_id)
                values (nextval('product_seq'), gen_random_uuid(), 'Star Food', ?, ?) returning id
                """, Long.class, price, categoryId);
    }

    private Long insertOrder(String status) {
        return jdbcTemplate.queryForObject("""
                insert into orders (id, reference, status, created_at)
                values (nextval('orders_seq'), gen_random_uuid(), ?, now()) returning id
                """, Long.class, status);
    }

    private void insertCosmoCat(String name) {
        jdbcTemplate.update("""
                insert into cosmo_cat (id, reference, name, home_planet)
                values (nextval('cosmo_cat_seq'), gen_random_uuid(), ?, 'MARS')
                """, name);
    }

    private void insertOrderItem(Long orderId, Long productId, int quantity) {
        jdbcTemplate.update("""
                insert into order_item (id, order_id, product_id, quantity, price_at_purchase)
                values (nextval('order_item_seq'), ?, ?, ?, 10.00)
                """, orderId, productId, quantity);
    }
}
