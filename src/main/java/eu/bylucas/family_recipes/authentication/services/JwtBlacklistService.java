package eu.bylucas.family_recipes.authentication.services;

import eu.bylucas.family_recipes.authentication.models.JwtBlacklist;
import eu.bylucas.family_recipes.authentication.repositories.JWTBlacklistRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtBlacklistService {
  private final JWTBlacklistRepository jwtBlacklistRepository;

  public void blacklistToken(String jti, String reason) {
    if (!isBlacklisted(jti)) {
      JwtBlacklist jwt = new JwtBlacklist();
      jwt.setToken(jti);
      jwt.setBlacklistedAt(Instant.now());
      jwt.setReason(reason);
      jwtBlacklistRepository.save(jwt);
    }
  }

  public boolean isBlacklisted(String jti) {
    return jwtBlacklistRepository.existsByToken(jti);
  }
}
