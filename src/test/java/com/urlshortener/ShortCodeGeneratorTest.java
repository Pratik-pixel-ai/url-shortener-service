package com.urlshortener;

import com.urlshortener.util.ShortCodeGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ShortCodeGenerator Tests")
class ShortCodeGeneratorTest {

    private final ShortCodeGenerator generator = new ShortCodeGenerator();

    @Test
    @DisplayName("Generated code should have default length of 7")
    void shouldGenerateDefaultLength() {
        String code = generator.generate();
        assertThat(code).hasSize(7);
    }

    @Test
    @DisplayName("Generated code should only contain alphanumeric characters")
    void shouldBeAlphanumeric() {
        String code = generator.generate();
        assertThat(code).matches("^[a-zA-Z0-9]+$");
    }

    @Test
    @DisplayName("Should generate reasonably unique codes")
    void shouldGenerateUniqueCodesWithHighProbability() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            codes.add(generator.generate());
        }
        // With 62^7 = 3.5 trillion possibilities, collisions in 1000 should be near 0
        assertThat(codes).hasSizeGreaterThan(990);
    }

    @Test
    @DisplayName("Base62 encode should produce deterministic result")
    void shouldEncodeBase62Deterministically() {
        assertThat(generator.encodeBase62(1)).isEqualTo("b");
        assertThat(generator.encodeBase62(62)).isEqualTo("ba");
        assertThat(generator.encodeBase62(0)).isEqualTo("a");
    }

    @Test
    @DisplayName("Valid alias should pass validation")
    void shouldAcceptValidAlias() {
        assertThat(generator.isValidAlias("my-link")).isTrue();
        assertThat(generator.isValidAlias("link_123")).isTrue();
        assertThat(generator.isValidAlias("ABC")).isTrue();
    }

    @Test
    @DisplayName("Invalid alias should fail validation")
    void shouldRejectInvalidAlias() {
        assertThat(generator.isValidAlias("ab")).isFalse();      // too short
        assertThat(generator.isValidAlias("has space")).isFalse(); // space
        assertThat(generator.isValidAlias("has@at")).isFalse();   // special char
        assertThat(generator.isValidAlias(null)).isFalse();        // null
    }
}
