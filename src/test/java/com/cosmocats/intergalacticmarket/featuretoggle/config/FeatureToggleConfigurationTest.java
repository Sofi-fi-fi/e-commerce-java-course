package com.cosmocats.intergalacticmarket.featuretoggle.config;

import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties.FeatureSettings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ConfigurableApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

@DisplayName("Feature toggles are bound from feature.<name>.enabled properties")
class FeatureToggleConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(FeatureToggleConfiguration.class);

    @Test
    void shouldReadTogglesFromApplicationProperties() {
        contextRunner.withInitializer(new ConfigDataApplicationContextInitializer())
                .run(context -> assertThat(context.getBean(FeatureToggleProperties.class).feature()).containsOnly(
                        entry("cosmoCats", new FeatureSettings(true)),
                        entry("kittyProducts", new FeatureSettings(false))));
    }

    @Test
    void shouldOverrideOnlyListedTogglesInDevProfile() {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(FeatureToggleConfiguration.class)
                .web(WebApplicationType.NONE)
                .bannerMode(Banner.Mode.OFF)
                .logStartupInfo(false)
                .profiles("dev")
                .run()) {
            assertThat(context.getBean(FeatureToggleProperties.class).feature()).containsOnly(
                    entry("cosmoCats", new FeatureSettings(true)),
                    entry("kittyProducts", new FeatureSettings(true)));
        }
    }

    @Test
    void shouldHaveNoTogglesWhenNothingIsConfigured() {
        contextRunner.run(context ->
                assertThat(context.getBean(FeatureToggleProperties.class).feature()).isEmpty());
    }
}
