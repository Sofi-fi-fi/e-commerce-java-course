package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggleService;
import com.cosmocats.intergalacticmarket.featuretoggle.aspect.FeatureToggleAspect;
import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleConfiguration;
import com.cosmocats.intergalacticmarket.featuretoggle.exception.FeatureNotAvailableException;
import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.repository.CosmoCatRepository;
import com.cosmocats.intergalacticmarket.service.CosmoCatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.List;
import java.util.UUID;

import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.COSMO_CATS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("CosmoCatServiceImpl behind the cosmoCats feature toggle")
class CosmoCatServiceImplTest {

    private static final List<CosmoCat> CATS_FROM_REPOSITORY = List.of(
            new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c02"), "Comet", "JUPITER"),
            new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c01"), "Nebula", "MARS"),
            new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c03"), "Orion", "SATURN"));

    private final CosmoCatRepository cosmoCatRepository = mock(CosmoCatRepository.class);

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(AopAutoConfiguration.class))
            .withUserConfiguration(FeatureToggleConfiguration.class, FeatureToggleService.class,
                    FeatureToggleAspect.class, CosmoCatServiceImpl.class)
            .withBean(CosmoCatRepository.class, () -> cosmoCatRepository);

    @BeforeEach
    void stubRepository() {
        when(cosmoCatRepository.findAll()).thenReturn(CATS_FROM_REPOSITORY);
    }

    @Test
    void shouldReturnCosmoCatsWhenFeatureIsEnabled() {
        contextRunner.withPropertyValues("feature.cosmoCats.enabled=true", "feature.kittyProducts.enabled=false")
                .run(context -> assertThat(context.getBean(CosmoCatService.class).getCosmoCats())
                        .extracting(CosmoCat::name)
                        .containsExactly("Comet", "Nebula", "Orion"));
    }

    @Test
    void shouldThrowWhenFeatureIsDisabled() {
        contextRunner.withPropertyValues("feature.cosmoCats.enabled=false")
                .run(context -> assertThatThrownBy(() -> context.getBean(CosmoCatService.class).getCosmoCats())
                        .isInstanceOf(FeatureNotAvailableException.class)
                        .hasMessage("Feature cosmoCats is not available"));

        verifyNoInteractions(cosmoCatRepository);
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
