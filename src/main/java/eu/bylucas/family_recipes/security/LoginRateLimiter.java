package eu.bylucas.family_recipes.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import eu.bylucas.family_recipes.authentication.exceptions.TooManyRequestsException;
import eu.bylucas.family_recipes.config.RateLimitProperties;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {

  private static final long MAX_KEYS = 100_000;

  private final RateLimitProperties properties;
  private final Cache<String, Bucket> emailBuckets;
  private final Cache<String, Bucket> ipBuckets;

  public LoginRateLimiter(RateLimitProperties properties) {
    this.properties = properties;
    this.emailBuckets = newCache(properties.window());
    this.ipBuckets = newCache(properties.window());
  }

  public void checkLogin(String ip, String email) {
    Bucket ipBucket = ipBuckets.get(ip, key -> newBucket(properties.perIp()));
    Bucket emailBucket =
        emailBuckets.get(normalize(email), key -> newBucket(properties.perEmail()));

    consumeOrThrow(ipBucket);
    consumeOrThrow(emailBucket);
  }

  private void consumeOrThrow(Bucket bucket) {
    ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
    if (!probe.isConsumed()) {
      long seconds = Duration.ofNanos(probe.getNanosToWaitForRefill()).toSeconds() + 1;
      throw new TooManyRequestsException(Duration.ofSeconds(seconds));
    }
  }

  // The email column is citext: "Bob@x.com" and "bob@x.com" are the same account.
  private String normalize(String email) {
    return email == null ? "" : email.trim().toLowerCase();
  }

  private Bucket newBucket(int capacity) {
    return Bucket.builder()
        .addLimit(limit -> limit.capacity(capacity).refillGreedy(capacity, properties.window()))
        .build();
  }

  // A bucket unused for a whole window is full again, so it can be forgotten.
  private static Cache<String, Bucket> newCache(Duration window) {
    return Caffeine.newBuilder().expireAfterAccess(window).maximumSize(MAX_KEYS).build();
  }
}
