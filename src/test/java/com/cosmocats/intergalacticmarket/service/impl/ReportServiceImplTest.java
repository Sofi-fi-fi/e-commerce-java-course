package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.model.PopularProduct;
import com.cosmocats.intergalacticmarket.repository.OrderRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReportServiceImpl unit tests")
class ReportServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private ReportServiceImpl reportService;

    @Test
    void shouldReturnPopularProductsWithoutCancelledOrders() {
        List<PopularProduct> popularProducts = List.of(
                new PopularProduct(UUID.fromString("00000000-0000-0000-0000-000000000001"), "Star Food", 5));
        when(orderRepository.findPopularProducts(OrderStatus.CANCELLED, 10)).thenReturn(popularProducts);

        assertThat(reportService.getPopularProducts(10)).isSameAs(popularProducts);
    }
}
