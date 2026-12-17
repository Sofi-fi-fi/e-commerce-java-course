package com.cosmocats.intergalacticmarket.featuretoggle.aspect;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggleService;
import com.cosmocats.intergalacticmarket.featuretoggle.annotation.FeatureToggle;
import com.cosmocats.intergalacticmarket.featuretoggle.config.FeatureToggleProperties;
import com.cosmocats.intergalacticmarket.featuretoggle.exception.FeatureNotAvailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.util.Map;

import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.COSMO_CATS;
import static com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles.KITTY_PRODUCTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FeatureToggleAspect unit tests")
class FeatureToggleAspectTest {

    private final FeatureToggleService featureToggleService = new FeatureToggleService(new FeatureToggleProperties(Map.of()));

    private ToggledBean target;
    private ToggledBean proxy;

    @BeforeEach
    void createProxy() {
        target = new ToggledBean();
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(target);
        proxyFactory.addAspect(new FeatureToggleAspect(featureToggleService));
        proxy = proxyFactory.getProxy();
    }

    @Test
    void shouldCallMethodAndReturnItsResultWhenFeatureIsEnabled() {
        featureToggleService.enable(COSMO_CATS);

        assertThat(proxy.cosmoCatsFeature()).isEqualTo("cosmo cats");
        assertThat(target.calls).isEqualTo(1);
    }

    @Test
    void shouldThrowAndNotCallMethodWhenFeatureIsDisabled() {
        featureToggleService.disable(COSMO_CATS);

        assertThatThrownBy(() -> proxy.cosmoCatsFeature())
                .isInstanceOf(FeatureNotAvailableException.class)
                .hasMessage("Feature cosmoCats is not available")
                .extracting(exception -> ((FeatureNotAvailableException) exception).getFeature())
                .isEqualTo(COSMO_CATS);
        assertThat(target.calls).isZero();
    }

    @Test
    void shouldCheckOnlyFeatureFromAnnotation() {
        featureToggleService.enable(COSMO_CATS);
        featureToggleService.disable(KITTY_PRODUCTS);

        assertThat(proxy.cosmoCatsFeature()).isEqualTo("cosmo cats");
        assertThatThrownBy(() -> proxy.kittyProductsFeature())
                .isInstanceOf(FeatureNotAvailableException.class)
                .hasMessage("Feature kittyProducts is not available");
    }

    @Test
    void shouldNotCheckMethodsWithoutAnnotation() {
        featureToggleService.disable(COSMO_CATS);
        featureToggleService.disable(KITTY_PRODUCTS);

        assertThat(proxy.methodWithoutToggle()).isEqualTo("always available");
    }

    @Test
    void shouldPassExceptionOfEnabledMethodUnchanged() {
        featureToggleService.enable(COSMO_CATS);

        assertThatThrownBy(() -> proxy.failingCosmoCatsFeature())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("method failed");
    }

    static class ToggledBean {

        private int calls;

        @FeatureToggle(COSMO_CATS)
        public String cosmoCatsFeature() {
            calls++;
            return "cosmo cats";
        }

        @FeatureToggle(KITTY_PRODUCTS)
        public String kittyProductsFeature() {
            return "kitty products";
        }

        @FeatureToggle(COSMO_CATS)
        public String failingCosmoCatsFeature() {
            throw new IllegalStateException("method failed");
        }

        public String methodWithoutToggle() {
            return "always available";
        }
    }
}
