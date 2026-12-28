package eu.bylucas.family_recipes.authentication.services;

import eu.bylucas.family_recipes.authentication.models.JwtBlacklist;
import eu.bylucas.family_recipes.authentication.repositories.JWTBlacklistRepository;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class JwtBlacklistService {
  private final JWTBlacklistRepository jwtBlacklistRepository;

  public void blacklistToken(String jti, String reason, Instant expiryDate) {
    if (!isBlacklisted(jti)) {
      JwtBlacklist jwt = new JwtBlacklist();
      jwt.setToken(jti);
      jwt.setBlacklistedAt(Instant.now());
      jwt.setReason(reason);
      jwt.setExpiryDate(expiryDate);
      jwtBlacklistRepository.save(jwt);
    }
  }

  public boolean isBlacklisted(String jti) {
    return jwtBlacklistRepository.existsByToken(jti);
  }

  @Scheduled(fixedRate = 1, timeUnit = TimeUnit.HOURS)
  @Transactional
  public void deleteExpiredTokens() {
    int deleted = jwtBlacklistRepository.deleteExpired(Instant.now());
    log.info("Deleted {} expired blacklisted tokens", deleted);
  }
}
