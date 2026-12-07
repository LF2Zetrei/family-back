package eu.bylucas.family_recipes.authentication.services;

import eu.bylucas.family_recipes.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
  // refresh token lifetime: jwtProperties.refreshTokenTtl()
  private final JwtProperties jwtProperties;
}
