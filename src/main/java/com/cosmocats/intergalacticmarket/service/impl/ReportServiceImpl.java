package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.model.PopularProduct;
import com.cosmocats.intergalacticmarket.repository.OrderRepository;
import com.cosmocats.intergalacticmarket.service.ReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReportServiceImpl implements ReportService {

    private final OrderRepository orderRepository;

    public ReportServiceImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PopularProduct> getPopularProducts(int limit) {
        return orderRepository.findPopularProducts(OrderStatus.CANCELLED, limit);
    }
}
