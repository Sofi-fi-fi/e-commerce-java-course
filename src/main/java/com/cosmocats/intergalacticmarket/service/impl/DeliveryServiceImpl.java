package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.client.DeliveryClient;
import com.cosmocats.intergalacticmarket.model.DeliveryQuote;
import com.cosmocats.intergalacticmarket.model.DeliveryTariff;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.service.DeliveryService;
import com.cosmocats.intergalacticmarket.service.ProductService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DeliveryServiceImpl implements DeliveryService {

    private final ProductService productService;
    private final DeliveryClient deliveryClient;

    public DeliveryServiceImpl(ProductService productService, DeliveryClient deliveryClient) {
        this.productService = productService;
        this.deliveryClient = deliveryClient;
    }

    @Override
    public DeliveryQuote getDeliveryQuote(UUID productId, String planet) {
        Product product = productService.getProductById(productId);
        DeliveryTariff tariff = deliveryClient.getTariffByPlanet(planet);
        return new DeliveryQuote(
                product.getId(),
                planet,
                tariff.cost(),
                tariff.days(),
                product.getPrice().add(tariff.cost()));
    }
}
