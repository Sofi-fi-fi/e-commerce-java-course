package com.cosmocats.intergalacticmarket.client.impl;

import com.cosmocats.intergalacticmarket.client.DeliveryClient;
import com.cosmocats.intergalacticmarket.client.DeliveryTariffResponse;
import com.cosmocats.intergalacticmarket.exception.DeliveryServiceBadResponseException;
import com.cosmocats.intergalacticmarket.exception.DeliveryServiceUnavailableException;
import com.cosmocats.intergalacticmarket.exception.PlanetNotServedException;
import com.cosmocats.intergalacticmarket.model.DeliveryTariff;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class RestDeliveryClient implements DeliveryClient {

    private final RestClient restClient;

    public RestDeliveryClient(
            RestClient.Builder restClientBuilder,
            @Value("${application.delivery-service.base-url}") String baseUrl,
            @Value("${application.delivery-service.connect-timeout}") Duration connectTimeout,
            @Value("${application.delivery-service.read-timeout}") Duration readTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        // the auto-configured builder keeps Spring Boot defaults (message converters, observability, interceptors)
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public DeliveryTariff getTariffByPlanet(String planet) {
        DeliveryTariffResponse response = requestTariff(planet);
        if (response == null || response.cost() == null || response.cost().signum() < 0
                || response.days() == null || response.days() < 0) {
            throw new DeliveryServiceBadResponseException("Delivery service returned an invalid tariff for " + planet);
        }
        return new DeliveryTariff(planet, response.cost(), response.days());
    }

    private DeliveryTariffResponse requestTariff(String planet) {
        try {
            return restClient.get()
                    .uri("/api/v1/tariffs/{planet}", planet)
                    .retrieve()
                    // the planet is not in the delivery network -> client error on our side (400)
                    .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, response) -> {
                        throw new PlanetNotServedException(planet);
                    })
                    // service is down or throttling us -> worth retrying later (503)
                    .onStatus(status -> status.is5xxServerError() || status.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS),
                            (request, response) -> {
                                throw new DeliveryServiceUnavailableException(
                                        "Delivery service responded with " + response.getStatusCode());
                            })
                    // any other error status means we cannot use the answer (502)
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new DeliveryServiceBadResponseException(
                                "Delivery service responded with " + response.getStatusCode());
                    })
                    .body(DeliveryTariffResponse.class);
        } catch (ResourceAccessException ex) {
            throw new DeliveryServiceUnavailableException("Delivery service is unreachable", ex);
        } catch (RestClientException ex) {
            throw new DeliveryServiceBadResponseException("Delivery service returned an unreadable response", ex);
        }
    }
}
