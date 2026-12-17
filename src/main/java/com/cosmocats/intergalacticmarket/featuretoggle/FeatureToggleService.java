package com.cosmocats.intergalacticmarket.featuretoggle;

import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class FeatureToggleService {

    private final Map<String, Boolean> toggles = new ConcurrentHashMap<>();

    public FeatureToggleService(FeatureToggleProperties featureToggleProperties) {
        featureToggleProperties.feature()
                .forEach((featureName, settings) -> toggles.put(normalize(featureName), settings.enabled()));
    }

    public boolean isEnabled(FeatureToggles feature) {
        return toggles.getOrDefault(normalize(feature.getFeatureName()), false);
    }

    public void enable(FeatureToggles feature) {
        toggles.put(normalize(feature.getFeatureName()), true);
    }

    public void disable(FeatureToggles feature) {
        toggles.put(normalize(feature.getFeatureName()), false);
    }

    private static String normalize(String featureName) {
        return featureName.replace("-", "").replace("_", "").toLowerCase(Locale.ROOT);
    }
}
