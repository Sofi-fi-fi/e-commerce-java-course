package com.cosmocats.intergalacticmarket.featuretoggle.annotation;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FeatureToggle {

    FeatureToggles value();
}
