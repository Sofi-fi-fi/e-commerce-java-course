package com.cosmocats.intergalacticmarket.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PageResponseDto")
class PageResponseDtoTest {

    @ParameterizedTest(name = "page={0}, size={1}, total={2} -> totalPages={3}, hasNext={4}")
    @CsvSource({
            "0, 10, 25, 3, true",
            "1, 10, 25, 3, true",
            "2, 10, 25, 3, false",
            "0, 10, 10, 1, false",
            "0, 10,  0, 0, false",
            "7, 10, 25, 3, false"
    })
    void shouldCalculateTotalPagesAndHasNext(int page, int size, long total, int expectedTotalPages, boolean expectedHasNext) {
        PageResponseDto<String> dto = PageResponseDto.of(List.of(), page, size, total);

        assertThat(dto.totalPages()).isEqualTo(expectedTotalPages);
        assertThat(dto.hasNext()).isEqualTo(expectedHasNext);
    }

    @Test
    void shouldKeepImmutableCopyOfContent() {
        List<String> content = new ArrayList<>(List.of("Star Food"));

        PageResponseDto<String> dto = PageResponseDto.of(content, 0, 10, 1);
        content.add("Comet Toy");

        assertThat(dto.content()).containsExactly("Star Food");
    }
}
