package com.cosmocats.intergalacticmarket.featuretoggle;

import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class FeatureToggleService {

    private static final Logger log = LoggerFactory.getLogger(FeatureToggleService.class);

    private final Map<String, Boolean> toggles = new ConcurrentHashMap<>();

    public FeatureToggleService(FeatureToggleProperties featureToggleProperties) {
        Set<String> knownFeatures = Arrays.stream(FeatureToggles.values())
                .map(feature -> normalize(feature.getFeatureName()))
                .collect(Collectors.toSet());

        featureToggleProperties.feature().forEach((featureName, settings) -> {
            addToggle(featureName, settings.enabled());
            if (!knownFeatures.contains(normalize(featureName))) {
                log.warn("Flag feature.{}.enabled does not match any feature", featureName);
            }
        });
        logFeatureStates();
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

    private void addToggle(String featureName, boolean enabled) {
        Boolean previous = toggles.putIfAbsent(normalize(featureName), enabled);
        if (previous != null && previous != enabled) {
            throw new IllegalStateException("Flag feature." + featureName + ".enabled is set twice with different values");
        }
    }

    private void logFeatureStates() {
        for (FeatureToggles feature : FeatureToggles.values()) {
            Boolean enabled = toggles.get(normalize(feature.getFeatureName()));
            if (enabled == null) {
                log.warn("Feature {} has no flag in the configuration, so it is disabled", feature.getFeatureName());
            } else {
                log.info("Feature {} is {}", feature.getFeatureName(), enabled ? "enabled" : "disabled");
            }
        }
    }

    private static String normalize(String featureName) {
        return featureName.replace("-", "").replace("_", "").toLowerCase(Locale.ROOT);
    }
}
