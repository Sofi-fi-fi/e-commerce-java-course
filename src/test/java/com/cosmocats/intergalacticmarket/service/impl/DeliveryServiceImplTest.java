package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.client.DeliveryClient;
import com.cosmocats.intergalacticmarket.exception.PlanetNotServedException;
import com.cosmocats.intergalacticmarket.exception.ProductNotFoundException;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.DeliveryQuote;
import com.cosmocats.intergalacticmarket.model.DeliveryTariff;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DeliveryServiceImpl unit tests")
class DeliveryServiceImplTest {

    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Product STAR_FOOD =
            new Product(PRODUCT_ID, "Star Food", new BigDecimal("15.99"), new Category(UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01"), "Food"));

    @Mock
    private ProductService productService;

    @Mock
    private DeliveryClient deliveryClient;

    @InjectMocks
    private DeliveryServiceImpl deliveryService;

    @Test
    void shouldAddDeliveryCostToProductPrice() {
        when(productService.getProductById(PRODUCT_ID)).thenReturn(STAR_FOOD);
        when(deliveryClient.getTariffByPlanet("MARS")).thenReturn(new DeliveryTariff("MARS", new BigDecimal("12.50"), 3));

        DeliveryQuote quote = deliveryService.getDeliveryQuote(PRODUCT_ID, "MARS");

        assertThat(quote.productId()).isEqualTo(PRODUCT_ID);
        assertThat(quote.planet()).isEqualTo("MARS");
        assertThat(quote.deliveryCost()).isEqualByComparingTo("12.50");
        assertThat(quote.deliveryDays()).isEqualTo(3);
        assertThat(quote.totalPrice()).isEqualByComparingTo("28.49"); // 15.99 + 12.50
    }

    @Test
    void shouldNormaliseMoneyToTwoDecimalPlaces() {
        when(productService.getProductById(PRODUCT_ID)).thenReturn(STAR_FOOD);
        when(deliveryClient.getTariffByPlanet("MARS")).thenReturn(new DeliveryTariff("MARS", new BigDecimal("12.5000"), 3));

        DeliveryQuote quote = deliveryService.getDeliveryQuote(PRODUCT_ID, "MARS");

        assertThat(quote.deliveryCost()).isEqualTo(new BigDecimal("12.50"));
        assertThat(quote.totalPrice()).isEqualTo(new BigDecimal("28.49"));
    }

    @Test
    void shouldAllowFreeDelivery() {
        when(productService.getProductById(PRODUCT_ID)).thenReturn(STAR_FOOD);
        when(deliveryClient.getTariffByPlanet("MOON")).thenReturn(new DeliveryTariff("MOON", BigDecimal.ZERO, 1));

        DeliveryQuote quote = deliveryService.getDeliveryQuote(PRODUCT_ID, "MOON");

        assertThat(quote.totalPrice()).isEqualByComparingTo("15.99");
    }

    @Test
    void shouldNotCallDeliveryServiceWhenProductDoesNotExist() {
        when(productService.getProductById(PRODUCT_ID)).thenThrow(new ProductNotFoundException(PRODUCT_ID));

        assertThatThrownBy(() -> deliveryService.getDeliveryQuote(PRODUCT_ID, "MARS"))
                .isInstanceOf(ProductNotFoundException.class);
        verifyNoInteractions(deliveryClient);
    }

    @Test
    void shouldPropagatePlanetNotServed() {
        when(productService.getProductById(PRODUCT_ID)).thenReturn(STAR_FOOD);
        when(deliveryClient.getTariffByPlanet("PLUTO")).thenThrow(new PlanetNotServedException("PLUTO"));

        assertThatThrownBy(() -> deliveryService.getDeliveryQuote(PRODUCT_ID, "PLUTO"))
                .isInstanceOf(PlanetNotServedException.class);
    }
}
