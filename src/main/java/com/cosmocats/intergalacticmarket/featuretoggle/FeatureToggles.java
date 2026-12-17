package com.cosmocats.intergalacticmarket.featuretoggle;

/** Every feature that can be switched on or off. The name is the key in the configuration: {@code feature.<name>.enabled}. */
public enum FeatureToggles {

    COSMO_CATS("cosmoCats"),
    KITTY_PRODUCTS("kittyProducts");

    private final String featureName;

    FeatureToggles(String featureName) {
        this.featureName = featureName;
    }

    public String getFeatureName() {
        return featureName;
    }
}
