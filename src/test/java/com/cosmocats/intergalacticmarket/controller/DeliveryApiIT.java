package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.PostgresTestConfiguration;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.repository.CategoryRepository;
import com.cosmocats.intergalacticmarket.repository.ProductRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.stream.Stream;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@DisplayName("Delivery API with the external delivery service stubbed by WireMock")
class DeliveryApiIT {

    private static final String DELIVERY_URL = "/api/v1/products/{id}/delivery";
    private static final UUID FOOD_ID = UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01"); // seeded category
    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID UNKNOWN_PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-00000000dead");
    private static final String MARS_TARIFF_URL = "/api/v1/tariffs/MARS";

    @RegisterExtension
    static WireMockExtension deliveryServiceStub = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void deliveryServiceProperties(DynamicPropertyRegistry registry) {
        registry.add("application.delivery-service.base-url", deliveryServiceStub::baseUrl);
        registry.add("application.delivery-service.read-timeout", () -> "500ms");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    /** Every test works with its own product (15.99), independent of the seeded catalog and of other test classes. */
    @BeforeEach
    void prepareProduct() {
        productJpaRepository.deleteAllInBatch();
        Category food = categoryRepository.findById(FOOD_ID).orElseThrow();
        productRepository.save(new Product(PRODUCT_ID, "Cosmic Star Treats", new BigDecimal("15.99"), food));
    }

    /** The first request to a freshly started WireMock server is slow, so it is made here and not inside a test. */
    @BeforeEach
    void warmUpDeliveryService() throws Exception {
        try (HttpClient httpClient = HttpClient.newHttpClient()) {
            httpClient.send(HttpRequest.newBuilder(URI.create(deliveryServiceStub.baseUrl() + "/__admin/mappings")).build(),
                    HttpResponse.BodyHandlers.discarding());
        }
        deliveryServiceStub.resetRequests();
    }

    // ---------- successful delivery quote ----------

    @Test
    void shouldReturnDeliveryQuoteBasedOnTariff() throws Exception {
        deliveryServiceStub.stubFor(WireMock.get(urlEqualTo(MARS_TARIFF_URL))
                .willReturn(okJson("""
                        {"planet": "MARS", "cost": 12.50, "days": 3}
                        """)));

        mockMvc.perform(get(DELIVERY_URL, PRODUCT_ID).param("planet", "MARS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.planet").value("MARS"))
                .andExpect(jsonPath("$.deliveryCost").value(12.5))
                .andExpect(jsonPath("$.deliveryDays").value(3))
                .andExpect(jsonPath("$.totalPrice").value(28.49)); // 15.99 + 12.50

        deliveryServiceStub.verify(1, getRequestedFor(urlEqualTo(MARS_TARIFF_URL)));
    }

    @Test
    void shouldAcceptSameDayDelivery() throws Exception {
        deliveryServiceStub.stubFor(WireMock.get(urlEqualTo(MARS_TARIFF_URL))
                .willReturn(okJson("""
                        {"planet": "MARS", "cost": 12.50, "days": 0}
                        """)));

        mockMvc.perform(get(DELIVERY_URL, PRODUCT_ID).param("planet", "MARS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryDays").value(0));
    }

    // ---------- planet is not served -> 400 ----------

    @Test
    void shouldReturn400WhenPlanetIsNotServed() throws Exception {
        deliveryServiceStub.stubFor(WireMock.get(urlEqualTo("/api/v1/tariffs/PLUTO")).willReturn(notFound()));

        mockMvc.perform(get(DELIVERY_URL, PRODUCT_ID).param("planet", "PLUTO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Planet not served"));
    }

    // ---------- service is down or throttling -> 503, worth retrying ----------

    static Stream<Arguments> unavailableServiceResponses() {
        return Stream.of(
                Arguments.of("500 Internal Server Error", serverError()),
                Arguments.of("503 Service Unavailable", aResponse().withStatus(503)),
                Arguments.of("429 Too Many Requests", aResponse().withStatus(429)),
                Arguments.of("dropped connection", aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)),
                Arguments.of("answer slower than read timeout", okJson("{\"planet\": \"MARS\", \"cost\": 12.50, \"days\": 3}")
                        .withFixedDelay(1500))
        );
    }

    @ParameterizedTest(name = "{0} -> 503")
    @MethodSource("unavailableServiceResponses")
    void shouldReturn503WhenDeliveryServiceIsUnavailable(String scenario, ResponseDefinitionBuilder response) throws Exception {
        deliveryServiceStub.stubFor(WireMock.get(urlEqualTo(MARS_TARIFF_URL)).willReturn(response));

        mockMvc.perform(get(DELIVERY_URL, PRODUCT_ID).param("planet", "MARS"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Delivery service unavailable"));
    }

    // ---------- service answered with something unusable -> 502, retrying will not help ----------

    static Stream<Arguments> unusableServiceResponses() {
        return Stream.of(
                Arguments.of("HTML page instead of JSON", aResponse().withStatus(200)
                        .withHeader("Content-Type", "text/html").withBody("<html>maintenance</html>")),
                Arguments.of("broken JSON", okJson("{\"planet\": \"MARS\", ")),
                Arguments.of("empty tariff", okJson("{}")),
                Arguments.of("negative cost", okJson("{\"planet\": \"MARS\", \"cost\": -1, \"days\": 3}")),
                Arguments.of("negative delivery days", okJson("{\"planet\": \"MARS\", \"cost\": 12.50, \"days\": -1}")),
                Arguments.of("400 Bad Request from the service", aResponse().withStatus(400))
        );
    }

    @ParameterizedTest(name = "{0} -> 502")
    @MethodSource("unusableServiceResponses")
    void shouldReturn502WhenDeliveryServiceAnswerIsUnusable(String scenario, ResponseDefinitionBuilder response) throws Exception {
        deliveryServiceStub.stubFor(WireMock.get(urlEqualTo(MARS_TARIFF_URL)).willReturn(response));

        mockMvc.perform(get(DELIVERY_URL, PRODUCT_ID).param("planet", "MARS"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Invalid response from delivery service"));
    }

    // ---------- the delivery service is not called at all ----------

    @Test
    void shouldNotCallDeliveryServiceWhenPlanetFormatIsInvalid() throws Exception {
        mockMvc.perform(get(DELIVERY_URL, PRODUCT_ID).param("planet", "mars"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"));

        deliveryServiceStub.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void shouldNotCallDeliveryServiceWhenProductDoesNotExist() throws Exception {
        mockMvc.perform(get(DELIVERY_URL, UNKNOWN_PRODUCT_ID).param("planet", "MARS"))
                .andExpect(status().isNotFound());

        deliveryServiceStub.verify(0, anyRequestedFor(anyUrl()));
    }
}
