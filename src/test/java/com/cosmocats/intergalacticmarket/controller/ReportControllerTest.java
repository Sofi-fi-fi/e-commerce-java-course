package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.mapper.ReportMapperImpl;
import com.cosmocats.intergalacticmarket.model.PopularProduct;
import com.cosmocats.intergalacticmarket.service.ReportService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
@Import(ReportMapperImpl.class)
@DisplayName("ReportController: HTTP contract")
class ReportControllerTest {

    private static final String POPULAR_PRODUCTS_URL = "/api/v1/reports/popular-products";
    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void shouldReturnPopularProducts() throws Exception {
        when(reportService.getPopularProducts(5)).thenReturn(List.of(new PopularProduct(PRODUCT_ID, "Star Food", 7)));

        mockMvc.perform(get(POPULAR_PRODUCTS_URL).param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].productId").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$[0].productName").value("Star Food"))
                .andExpect(jsonPath("$[0].totalQuantity").value(7));
    }

    @Test
    void shouldUseDefaultLimit() throws Exception {
        when(reportService.getPopularProducts(10)).thenReturn(List.of(new PopularProduct(PRODUCT_ID, "Star Food", 7)));

        mockMvc.perform(get(POPULAR_PRODUCTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @ParameterizedTest(name = "limit={0} returns 400")
    @ValueSource(strings = {"0", "101"})
    void shouldRejectOutOfRangeLimit(String limit) throws Exception {
        mockMvc.perform(get(POPULAR_PRODUCTS_URL).param("limit", limit))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("limit")));

        verifyNoInteractions(reportService);
    }
}
