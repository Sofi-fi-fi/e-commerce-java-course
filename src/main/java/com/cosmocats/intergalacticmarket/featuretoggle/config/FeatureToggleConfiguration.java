package com.cosmocats.intergalacticmarket.featuretoggle.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(FeatureToggleProperties.class)
public class FeatureToggleConfiguration {
}
