package com.cosmocats.intergalacticmarket.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CosmicWordValidator")
class CosmicWordValidatorTest {

    private final CosmicWordValidator validator = new CosmicWordValidator();

    @ParameterizedTest(name = "{0} is valid")
    @ValueSource(strings = {"Star", "Supernova Star Food", "galaxy-toy", "COMET scratcher", "nebula", "Cosmic Treats", "toy#star"})
    void shouldAcceptNameContainingWholeCosmicWord(String name) {
        assertThat(validator.isValid(name, null)).isTrue();
    }

    @ParameterizedTest(name = "{0} is invalid")
    @ValueSource(strings = {"Mustard", "Costar mug", "Starship", "Galaxies", "Simple cat food"})
    void shouldRejectNameWithoutWholeCosmicWord(String name) {
        assertThat(validator.isValid(name, null)).isFalse();
    }

    @ParameterizedTest(name = "{0} is left to @NotBlank")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldTreatNullAndBlankAsValid(String name) {
        assertThat(validator.isValid(name, null)).isTrue();
    }
}
