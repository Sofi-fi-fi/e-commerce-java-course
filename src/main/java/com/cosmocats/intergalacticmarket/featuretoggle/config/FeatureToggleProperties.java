package com.cosmocats.intergalacticmarket.featuretoggle.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties
public record FeatureToggleProperties(Map<String, FeatureSettings> feature) {

    public FeatureToggleProperties {
        feature = feature == null ? Map.of() : Map.copyOf(feature);
    }

    public record FeatureSettings(boolean enabled) {
    }
}
