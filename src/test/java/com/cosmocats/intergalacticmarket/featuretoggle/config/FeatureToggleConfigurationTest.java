package com.cosmocats.intergalacticmarket.featuretoggle.config;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggleService;
import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties.FeatureSettings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.util.Map;

import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.COSMO_CATS;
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
    void shouldEnableFeatureWithEnvironmentVariableOnly() {
        contextRunner.withUserConfiguration(FeatureToggleService.class)
                .withInitializer(context -> context.getEnvironment().getPropertySources().replace(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                        new SystemEnvironmentPropertySource(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                                Map.of("FEATURE_COSMOCATS_ENABLED", "true"))))
                .run(context -> assertThat(context.getBean(FeatureToggleService.class).isEnabled(COSMO_CATS)).isTrue());
    }

    @Test
    void shouldHaveNoTogglesWhenNothingIsConfigured() {
        contextRunner.run(context ->
                assertThat(context.getBean(FeatureToggleProperties.class).feature()).isEmpty());
    }
}
