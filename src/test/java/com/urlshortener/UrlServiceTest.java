package com.urlshortener;

import com.urlshortener.dto.UrlDtos.*;
import com.urlshortener.exception.UrlShortenerExceptions.*;
import com.urlshortener.model.Url;
import com.urlshortener.repository.UrlRepository;
import com.urlshortener.service.UrlService;
import com.urlshortener.util.ShortCodeGenerator;
import com.urlshortener.util.UrlValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UrlService Tests")
class UrlServiceTest {

    @Mock private UrlRepository urlRepository;
    @Mock private ShortCodeGenerator shortCodeGenerator;
    @Mock private UrlValidator urlValidator;
    @Mock private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private UrlService urlService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(urlService, "baseUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(urlService, "maxRetries", 5);
    }

    // ──────────────────────────────────────────────────────────
    // CREATE URL TESTS
    // ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createUrl()")
    class CreateUrlTests {

        @Test
        @DisplayName("Should create a URL with a generated short code")
        void shouldCreateUrlWithGeneratedCode() {
            CreateUrlRequest request = CreateUrlRequest.builder()
                    .originalUrl("https://example.com")
                    .build();

            Url savedUrl = buildUrl("abc1234", "https://example.com");

            when(urlValidator.normalize(anyString())).thenReturn("https://example.com");
            when(urlValidator.isValid(anyString())).thenReturn(true);
            when(shortCodeGenerator.generate()).thenReturn("abc1234");
            when(urlRepository.existsByShortCode("abc1234")).thenReturn(false);
            when(urlRepository.save(any(Url.class))).thenReturn(savedUrl);

            UrlResponse response = urlService.createUrl(request);

            assertThat(response.getShortCode()).isEqualTo("abc1234");
            assertThat(response.getOriginalUrl()).isEqualTo("https://example.com");
            assertThat(response.getShortUrl()).isEqualTo("http://localhost:8080/abc1234");
            verify(urlRepository).save(any(Url.class));
        }

        @Test
        @DisplayName("Should create a URL with a custom alias")
        void shouldCreateUrlWithCustomAlias() {
            CreateUrlRequest request = CreateUrlRequest.builder()
                    .originalUrl("https://example.com")
                    .customAlias("my-link")
                    .build();

            Url savedUrl = buildUrl("my-link", "https://example.com");

            when(urlValidator.normalize(anyString())).thenReturn("https://example.com");
            when(urlValidator.isValid(anyString())).thenReturn(true);
            when(shortCodeGenerator.isValidAlias("my-link")).thenReturn(true);
            when(urlRepository.existsByShortCode("my-link")).thenReturn(false);
            when(urlRepository.existsByCustomAlias("my-link")).thenReturn(false);
            when(urlRepository.save(any(Url.class))).thenReturn(savedUrl);

            UrlResponse response = urlService.createUrl(request);

            assertThat(response.getShortCode()).isEqualTo("my-link");
        }

        @Test
        @DisplayName("Should throw InvalidUrlException for invalid URL")
        void shouldThrowForInvalidUrl() {
            CreateUrlRequest request = CreateUrlRequest.builder()
                    .originalUrl("not-a-url")
                    .build();

            when(urlValidator.normalize(anyString())).thenReturn("not-a-url");
            when(urlValidator.isValid(anyString())).thenReturn(false);

            assertThatThrownBy(() -> urlService.createUrl(request))
                    .isInstanceOf(InvalidUrlException.class)
                    .hasMessageContaining("Invalid or unsafe URL");
        }

        @Test
        @DisplayName("Should throw AliasAlreadyExistsException when alias is taken")
        void shouldThrowWhenAliasIsTaken() {
            CreateUrlRequest request = CreateUrlRequest.builder()
                    .originalUrl("https://example.com")
                    .customAlias("taken")
                    .build();

            when(urlValidator.normalize(anyString())).thenReturn("https://example.com");
            when(urlValidator.isValid(anyString())).thenReturn(true);
            when(shortCodeGenerator.isValidAlias("taken")).thenReturn(true);
            when(urlRepository.existsByShortCode("taken")).thenReturn(true);

            assertThatThrownBy(() -> urlService.createUrl(request))
                    .isInstanceOf(AliasAlreadyExistsException.class)
                    .hasMessageContaining("taken");
        }
    }

    // ──────────────────────────────────────────────────────────
    // RESOLVE URL TESTS
    // ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("resolveUrl()")
    class ResolveUrlTests {

        @Test
        @DisplayName("Should resolve a valid short code")
        void shouldResolveValidCode() {
            Url url = buildUrl("abc1234", "https://example.com");
            when(urlRepository.findByShortCode("abc1234")).thenReturn(Optional.of(url));

            Url result = urlService.resolveUrl("abc1234");

            assertThat(result.getOriginalUrl()).isEqualTo("https://example.com");
        }

        @Test
        @DisplayName("Should throw UrlNotFoundException for unknown code")
        void shouldThrowForUnknownCode() {
            when(urlRepository.findByShortCode("unknown")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> urlService.resolveUrl("unknown"))
                    .isInstanceOf(UrlNotFoundException.class);
        }

        @Test
        @DisplayName("Should throw UrlExpiredException for expired URL")
        void shouldThrowForExpiredUrl() {
            Url url = buildUrl("abc1234", "https://example.com");
            url.setExpiresAt(LocalDateTime.now().minusDays(1));

            when(urlRepository.findByShortCode("abc1234")).thenReturn(Optional.of(url));

            assertThatThrownBy(() -> urlService.resolveUrl("abc1234"))
                    .isInstanceOf(UrlExpiredException.class);
        }

        @Test
        @DisplayName("Should throw UrlInactiveException for deactivated URL")
        void shouldThrowForInactiveUrl() {
            Url url = buildUrl("abc1234", "https://example.com");
            url.setActive(false);

            when(urlRepository.findByShortCode("abc1234")).thenReturn(Optional.of(url));

            assertThatThrownBy(() -> urlService.resolveUrl("abc1234"))
                    .isInstanceOf(UrlInactiveException.class);
        }
    }

    // ──────────────────────────────────────────────────────────
    // HELPERS
    // ──────────────────────────────────────────────────────────

    private Url buildUrl(String code, String original) {
        return Url.builder()
                .id(1L)
                .shortCode(code)
                .originalUrl(original)
                .clickCount(0L)
                .active(true)
                .passwordProtected(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
