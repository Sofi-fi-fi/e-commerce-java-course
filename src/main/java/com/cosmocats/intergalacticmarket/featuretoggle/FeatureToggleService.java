package com.cosmocats.intergalacticmarket.featuretoggle;

import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class FeatureToggleService {

    // requests read the toggles from different threads while enable() or disable() may change them
    private final Map<String, Boolean> toggles = new ConcurrentHashMap<>();

    public FeatureToggleService(FeatureToggleProperties featureToggleProperties) {
        featureToggleProperties.feature()
                .forEach((featureName, settings) -> toggles.put(featureName, settings.enabled()));
    }

    /** A feature that is missing in the configuration is disabled. */
    public boolean isEnabled(FeatureToggles feature) {
        return toggles.getOrDefault(feature.getFeatureName(), false);
    }

    public void enable(FeatureToggles feature) {
        toggles.put(feature.getFeatureName(), true);
    }

    public void disable(FeatureToggles feature) {
        toggles.put(feature.getFeatureName(), false);
    }
}
