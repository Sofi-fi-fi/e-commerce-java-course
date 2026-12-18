package com.cosmocats.intergalacticmarket.featuretoggle.exception;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles;

public class FeatureNotAvailableException extends RuntimeException {

    private final FeatureToggles feature;

    public FeatureNotAvailableException(FeatureToggles feature) {
        super("Feature " + feature.getFeatureName() + " is not available");
        this.feature = feature;
    }

    public FeatureToggles getFeature() {
        return feature;
    }
}
