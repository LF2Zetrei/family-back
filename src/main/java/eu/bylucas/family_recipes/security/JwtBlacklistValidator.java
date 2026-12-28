package eu.bylucas.family_recipes.security;

import eu.bylucas.family_recipes.authentication.services.JwtBlacklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtBlacklistValidator implements OAuth2TokenValidator<Jwt> {

  private final JwtBlacklistService jwtBlacklistService;

  @Override
  public OAuth2TokenValidatorResult validate(Jwt token) {
    if (jwtBlacklistService.isBlacklisted(token.getId())) {
      return OAuth2TokenValidatorResult.failure(
          new OAuth2Error("invalid_token", "The token has been revoked", null));
    }

    return OAuth2TokenValidatorResult.success();
  }
}
