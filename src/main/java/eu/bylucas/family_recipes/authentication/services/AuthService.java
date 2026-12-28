package eu.bylucas.family_recipes.authentication.services;

import eu.bylucas.family_recipes.authentication.dtos.JWTResponse;
import eu.bylucas.family_recipes.authentication.dtos.LoginRequest;
import eu.bylucas.family_recipes.authentication.dtos.MessageResponse;
import eu.bylucas.family_recipes.authentication.dtos.RefreshTokenRequest;
import eu.bylucas.family_recipes.authentication.dtos.RegisterRequest;
import eu.bylucas.family_recipes.authentication.exceptions.EmailAlreadyUsedException;
import eu.bylucas.family_recipes.authentication.exceptions.InvalidCredentialsException;
import eu.bylucas.family_recipes.authentication.exceptions.InvalidRefreshTokenException;
import eu.bylucas.family_recipes.authentication.models.RefreshTokens;
import eu.bylucas.family_recipes.authentication.repositories.RefreshTokenRepository;
import eu.bylucas.family_recipes.config.JwtProperties;
import eu.bylucas.family_recipes.security.JwtTokenService;
import eu.bylucas.family_recipes.security.JwtUtils;
import eu.bylucas.family_recipes.security.LoginRateLimiter;
import eu.bylucas.family_recipes.security.TokenHasher;
import eu.bylucas.family_recipes.users.models.UserEntity;
import eu.bylucas.family_recipes.users.repositories.UserRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
  // refresh token lifetime: jwtProperties.refreshTokenTtl()
  private final JwtProperties jwtProperties;
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtTokenService jwtTokenService;
  private final RefreshTokenRepository refreshTokenRepository;
  private final JwtBlacklistService jwtBlacklistService;
  private final TokenHasher tokenHasher;
  private final LoginRateLimiter loginRateLimiter;

  @Transactional
  public MessageResponse register(RegisterRequest registerRequest) {
    if (userRepository.existsByEmail(registerRequest.email())) {
      throw new EmailAlreadyUsedException(registerRequest.email());
    }

    UserEntity user = new UserEntity();
    user.setName(registerRequest.name());
    user.setEmail(registerRequest.email());
    user.setPasswordHash(passwordEncoder.encode(registerRequest.password()));
    userRepository.save(user);

    return new MessageResponse("User registered successfully");
  }

  @Transactional
  public JWTResponse login(LoginRequest loginRequest, String ip) {
    loginRateLimiter.checkLogin(ip, loginRequest.email());
    UserEntity user =
        userRepository
            .findByEmail(loginRequest.email())
            .orElseThrow(InvalidCredentialsException::new);

    if (!passwordEncoder.matches(loginRequest.password(), user.getPasswordHash())) {
      throw new InvalidCredentialsException();
    }

    String jwt = jwtTokenService.generateAccessToken(user);
    String refreshToken = createRefreshToken(user);

    return new JWTResponse(jwt, user.getEmail(), refreshToken);
  }

  @Transactional
  public JWTResponse refreshToken(RefreshTokenRequest refreshTokenRequest) {
    RefreshTokens oldtoken =
        refreshTokenRepository
            .findByToken(tokenHasher.hash(refreshTokenRequest.refreshToken()))
            .orElseThrow(InvalidRefreshTokenException::new);

    if (oldtoken.getExpiryDate().isBefore(Instant.now())) {
      refreshTokenRepository.delete(oldtoken);
      throw new InvalidRefreshTokenException();
    }

    String newRefreshToken = createRefreshToken(oldtoken.getUser());

    String newJwt = jwtTokenService.generateAccessToken(oldtoken.getUser());

    return new JWTResponse(newJwt, oldtoken.getUser().getEmail(), newRefreshToken);
  }

  @Transactional
  public MessageResponse logout(Jwt jwt) {
    UUID userId = JwtUtils.getUserId(jwt);
    refreshTokenRepository.deleteByUserId(userId);
    jwtBlacklistService.blacklistToken(jwt.getId(), "logout", jwt.getExpiresAt());

    return new MessageResponse("User logout successfully");
  }

  private String createRefreshToken(UserEntity user) {
    RefreshTokens refreshToken =
        refreshTokenRepository
            .findByUserId(user.getId())
            .orElseGet(() -> {
              RefreshTokens newToken = new RefreshTokens();
              newToken.setUser(user);
              return newToken;
            });

    String rawToken = UUID.randomUUID().toString();

    refreshToken.setToken(tokenHasher.hash(rawToken));
    refreshToken.setExpiryDate(Instant.now().plus(jwtProperties.refreshTokenTtl()));

    refreshTokenRepository.save(refreshToken);

    return rawToken;
  }
}
