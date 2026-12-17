package com.cosmocats.intergalacticmarket.service;

import com.cosmocats.intergalacticmarket.model.PopularProduct;

import java.util.List;

public interface ReportService {

    List<PopularProduct> getPopularProducts(int limit);
}
