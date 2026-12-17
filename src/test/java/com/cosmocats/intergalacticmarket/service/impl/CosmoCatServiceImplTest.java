package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggleService;
import com.cosmocats.intergalacticmarket.featuretoggle.aspect.FeatureToggleAspect;
import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleConfiguration;
import com.cosmocats.intergalacticmarket.featuretoggle.exception.FeatureNotAvailableException;
import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.service.CosmoCatService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.COSMO_CATS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("CosmoCatServiceImpl behind the cosmoCats feature toggle")
class CosmoCatServiceImplTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(AopAutoConfiguration.class))
            .withUserConfiguration(FeatureToggleConfiguration.class, FeatureToggleService.class,
                    FeatureToggleAspect.class, CosmoCatServiceImpl.class);

    @Test
    void shouldReturnCosmoCatsWhenFeatureIsEnabled() {
        contextRunner.withPropertyValues("feature.cosmoCats.enabled=true", "feature.kittyProducts.enabled=false")
                .run(context -> assertThat(context.getBean(CosmoCatService.class).getCosmoCats())
                        .extracting(CosmoCat::name)
                        .containsExactly("Nebula", "Comet", "Orion"));
    }

    @Test
    void shouldThrowWhenFeatureIsDisabled() {
        contextRunner.withPropertyValues("feature.cosmoCats.enabled=false")
                .run(context -> assertThatThrownBy(() -> context.getBean(CosmoCatService.class).getCosmoCats())
                        .isInstanceOf(FeatureNotAvailableException.class)
                        .hasMessage("Feature cosmoCats is not available"));
    }

    @Test
    void shouldThrowWhenFeatureIsNotConfigured() {
        contextRunner.run(context -> assertThatThrownBy(() -> context.getBean(CosmoCatService.class).getCosmoCats())
                .isInstanceOf(FeatureNotAvailableException.class));
    }

    @Test
    void shouldFollowToggleSwitchedWhileApplicationIsRunning() {
        contextRunner.withPropertyValues("feature.cosmoCats.enabled=true")
                .run(context -> {
                    CosmoCatService cosmoCatService = context.getBean(CosmoCatService.class);
                    FeatureToggleService featureToggleService = context.getBean(FeatureToggleService.class);

                    featureToggleService.disable(COSMO_CATS);
                    assertThatThrownBy(cosmoCatService::getCosmoCats).isInstanceOf(FeatureNotAvailableException.class);

                    featureToggleService.enable(COSMO_CATS);
                    assertThat(cosmoCatService.getCosmoCats()).hasSize(3);
                });
    }
}
