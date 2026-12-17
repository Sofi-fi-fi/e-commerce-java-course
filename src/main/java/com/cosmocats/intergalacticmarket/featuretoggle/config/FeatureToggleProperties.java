package com.cosmocats.intergalacticmarket.featuretoggle.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * Binds {@code feature.<name>.enabled} properties to a map: feature name -> settings.
 * There is no prefix because the component name "feature" is already the first part of the key.
 */
@ConfigurationProperties
public record FeatureToggleProperties(Map<String, FeatureSettings> feature) {

    public FeatureToggleProperties {
        feature = feature == null ? Map.of() : Map.copyOf(feature);
    }

    public record FeatureSettings(boolean enabled) {
    }
}
