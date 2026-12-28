package eu.bylucas.family_recipes.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "rate-limit.login")
@Validated
public record RateLimitProperties(
    @Positive int perEmail, @Positive int perIp, @NotNull Duration window) {}
