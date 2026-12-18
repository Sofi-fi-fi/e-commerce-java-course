package com.cosmocats.intergalacticmarket.featuretoggle;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties;
import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties.FeatureSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.COSMO_CATS;
import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.KITTY_PRODUCTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FeatureToggleService unit tests")
class FeatureToggleServiceTest {

    private final FeatureToggleService featureToggleService = new FeatureToggleService(new FeatureToggleProperties(Map.of(
            "cosmoCats", new FeatureSettings(true),
            "kittyProducts", new FeatureSettings(false))));

    private final Logger serviceLogger = (Logger) LoggerFactory.getLogger(FeatureToggleService.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void captureLogs() {
        logs.start();
        serviceLogger.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        serviceLogger.detachAppender(logs);
    }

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

    @Test
    void shouldLogStateOfEveryFeatureAtStartup() {
        serviceWith(Map.of("cosmoCats", new FeatureSettings(true), "kittyProducts", new FeatureSettings(false)));

        assertThat(loggedMessages()).containsExactly(
                "INFO Feature cosmoCats is enabled",
                "INFO Feature kittyProducts is disabled");
    }

    @Test
    void shouldWarnAboutFeatureWithoutFlag() {
        serviceWith(Map.of("cosmoCats", new FeatureSettings(true)));

        assertThat(loggedMessages()).contains("WARN Feature kittyProducts has no flag in the configuration, so it is disabled");
    }

    @Test
    void shouldWarnAboutFlagWithoutFeature() {
        serviceWith(Map.of("cosmoCat", new FeatureSettings(true), "kittyProducts", new FeatureSettings(false)));

        assertThat(loggedMessages()).contains(
                "WARN Flag feature.cosmoCat.enabled does not match any feature",
                "WARN Feature cosmoCats has no flag in the configuration, so it is disabled");
    }

    @Test
    void shouldTreatSameFlagFromTwoSourcesAsOneFlag() {
        FeatureToggleService service = serviceWith(Map.of(
                "cosmoCats", new FeatureSettings(false),
                "cosmocats", new FeatureSettings(false),
                "kittyProducts", new FeatureSettings(false)));

        assertThat(service.isEnabled(COSMO_CATS)).isFalse();
        assertThat(loggedMessages()).noneMatch(message -> message.startsWith("WARN"));
    }

    @Test
    void shouldFailWhenSameFlagHasDifferentValues() {
        assertThatThrownBy(() -> serviceWith(Map.of(
                "cosmoCats", new FeatureSettings(true),
                "cosmo-cats", new FeatureSettings(false))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageEndingWith("is set twice with different values");
    }

    private static FeatureToggleService serviceWith(Map<String, FeatureSettings> toggles) {
        return new FeatureToggleService(new FeatureToggleProperties(toggles));
    }

    private List<String> loggedMessages() {
        return logs.list.stream()
                .map(event -> event.getLevel() + " " + event.getFormattedMessage())
                .toList();
    }
}
