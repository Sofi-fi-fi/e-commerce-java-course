package com.cosmocats.intergalacticmarket.featuretoggle;

import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties;
import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties.FeatureSettings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.COSMO_CATS;
import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.KITTY_PRODUCTS;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("FeatureToggleService unit tests")
class FeatureToggleServiceTest {

    private final FeatureToggleService featureToggleService = new FeatureToggleService(new FeatureToggleProperties(Map.of(
            "cosmoCats", new FeatureSettings(true),
            "kittyProducts", new FeatureSettings(false))));

    @Test
    void shouldReadInitialStateFromProperties() {
        assertThat(featureToggleService.isEnabled(COSMO_CATS)).isTrue();
        assertThat(featureToggleService.isEnabled(KITTY_PRODUCTS)).isFalse();
    }

    @ParameterizedTest(name = "key \"{0}\" enables cosmoCats")
    @ValueSource(strings = {"cosmocats", "cosmo-cats", "cosmo_cats", "COSMO_CATS"})
    void shouldFindFeatureWhenKeyIsWrittenInAnotherForm(String key) {
        FeatureToggleService service = new FeatureToggleService(new FeatureToggleProperties(Map.of(key, new FeatureSettings(true))));

        assertThat(service.isEnabled(COSMO_CATS)).isTrue();
    }

    @Test
    void shouldTreatFeatureMissingInConfigurationAsDisabled() {
        FeatureToggleService withoutToggles = new FeatureToggleService(new FeatureToggleProperties(null));

        assertThat(withoutToggles.isEnabled(COSMO_CATS)).isFalse();
    }

    @Test
    void shouldEnableOnlyRequestedFeature() {
        featureToggleService.disable(COSMO_CATS);

        featureToggleService.enable(KITTY_PRODUCTS);

        assertThat(featureToggleService.isEnabled(KITTY_PRODUCTS)).isTrue();
        assertThat(featureToggleService.isEnabled(COSMO_CATS)).isFalse();
    }

    @Test
    void shouldDisableOnlyRequestedFeature() {
        featureToggleService.enable(KITTY_PRODUCTS);

        featureToggleService.disable(COSMO_CATS);

        assertThat(featureToggleService.isEnabled(COSMO_CATS)).isFalse();
        assertThat(featureToggleService.isEnabled(KITTY_PRODUCTS)).isTrue();
    }
}
