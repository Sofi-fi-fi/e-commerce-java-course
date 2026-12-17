package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.exception.OrderNotFoundException;
import com.cosmocats.intergalacticmarket.exception.OrderStatusChangeException;
import com.cosmocats.intergalacticmarket.exception.OrderedProductNotFoundException;
import com.cosmocats.intergalacticmarket.model.Cart;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderLine;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.repository.OrderRepository;
import com.cosmocats.intergalacticmarket.service.OrderService;
import com.cosmocats.intergalacticmarket.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;

    public OrderServiceImpl(OrderRepository orderRepository, ProductService productService) {
        this.orderRepository = orderRepository;
        this.productService = productService;
    }

    @Override
    @Transactional(readOnly = true)
    public Order getOrderById(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Override
    @Transactional
    public Order createOrder(List<OrderLine> orderLines) {
        Cart cart = fillCart(orderLines);
        Instant createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        return orderRepository.save(Order.fromCart(UUID.randomUUID(), cart, createdAt));
    }

    @Override
    @Transactional
    public Order changeOrderStatus(UUID id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        if (!order.getStatus().canChangeTo(newStatus)) {
            throw new OrderStatusChangeException(id, order.getStatus(), newStatus);
        }
        return orderRepository.updateStatus(id, newStatus)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Override
    @Transactional
    public void deleteOrderById(UUID id) {
        orderRepository.deleteById(id);
    }

    private Cart fillCart(List<OrderLine> orderLines) {
        List<UUID> productIds = orderLines.stream().map(OrderLine::productId).toList();
        Map<UUID, Product> productsById = productService.getProductsByIds(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Cart cart = new Cart(UUID.randomUUID());
        orderLines.forEach(orderLine -> {
            Product product = Optional.ofNullable(productsById.get(orderLine.productId()))
                    .orElseThrow(() -> new OrderedProductNotFoundException(orderLine.productId()));
            cart.addItem(product, orderLine.quantity());
        });
        return cart;
    }
}
