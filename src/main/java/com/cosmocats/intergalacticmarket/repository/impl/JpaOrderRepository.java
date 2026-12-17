package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.exception.OrderedProductNotFoundException;
import com.cosmocats.intergalacticmarket.mapper.OrderEntityMapper;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.model.PopularProduct;
import com.cosmocats.intergalacticmarket.repository.OrderRepository;
import com.cosmocats.intergalacticmarket.repository.entity.OrderEntity;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderItemJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.KeyType;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class JpaOrderRepository implements OrderRepository {

    private final OrderJpaRepository orderJpaRepository;
    private final OrderItemJpaRepository orderItemJpaRepository;
    private final ProductJpaRepository productJpaRepository;
    private final OrderEntityMapper orderEntityMapper;
    private final EntityManager entityManager;

    public JpaOrderRepository(OrderJpaRepository orderJpaRepository,
                              OrderItemJpaRepository orderItemJpaRepository,
                              ProductJpaRepository productJpaRepository,
                              OrderEntityMapper orderEntityMapper,
                              EntityManager entityManager) {
        this.orderJpaRepository = orderJpaRepository;
        this.orderItemJpaRepository = orderItemJpaRepository;
        this.productJpaRepository = productJpaRepository;
        this.orderEntityMapper = orderEntityMapper;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return findByNaturalId(id).map(orderEntityMapper::toOrder);
    }

    @Override
    public Order save(Order order) {
        List<UUID> productIds = order.getItems().stream().map(OrderItem::productId).toList();
        Map<UUID, ProductEntity> productsById = productJpaRepository.findAllByReferenceIn(productIds).stream()
                .collect(Collectors.toMap(ProductEntity::getReference, Function.identity()));

        OrderEntity orderEntity = new OrderEntity(order.getId(), order.getStatus(), order.getCreatedAt());
        order.getItems().forEach(item -> orderEntity.addItem(
                findProductEntity(productsById, item.productId()), item.quantity(), item.priceAtPurchase()));
        return orderEntityMapper.toOrder(orderJpaRepository.save(orderEntity));
    }

    @Override
    public Optional<Order> updateStatus(UUID id, OrderStatus status) {
        return findByNaturalId(id)
                .map(orderEntity -> {
                    orderEntity.setStatus(status);
                    return orderEntityMapper.toOrder(orderEntity);
                });
    }

    @Override
    public void deleteById(UUID id) {
        findByNaturalId(id).ifPresent(orderEntity -> {
            orderItemJpaRepository.deleteAll(orderEntity.getItems());
            orderJpaRepository.delete(orderEntity);
        });
    }

    @Override
    public List<PopularProduct> findPopularProducts(OrderStatus excludedStatus, int limit) {
        return orderJpaRepository.findPopularProducts(excludedStatus, Limit.of(limit)).stream()
                .map(orderEntityMapper::toPopularProduct)
                .toList();
    }

    private ProductEntity findProductEntity(Map<UUID, ProductEntity> productsById, UUID productId) {
        return Optional.ofNullable(productsById.get(productId))
                .orElseThrow(() -> new OrderedProductNotFoundException(productId));
    }

    private Optional<OrderEntity> findByNaturalId(UUID id) {
        return Optional.ofNullable(entityManager.find(OrderEntity.class, id, KeyType.NATURAL));
    }
}
