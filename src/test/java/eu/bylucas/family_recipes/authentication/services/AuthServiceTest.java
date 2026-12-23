package eu.bylucas.family_recipes.authentication.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import eu.bylucas.family_recipes.authentication.dtos.JWTResponse;
import eu.bylucas.family_recipes.authentication.dtos.LoginRequest;
import eu.bylucas.family_recipes.authentication.dtos.RefreshTokenRequest;
import eu.bylucas.family_recipes.authentication.dtos.RegisterRequest;
import eu.bylucas.family_recipes.authentication.exceptions.EmailAlreadyUsedException;
import eu.bylucas.family_recipes.authentication.exceptions.InvalidCredentialsException;
import eu.bylucas.family_recipes.authentication.exceptions.InvalidRefreshTokenException;
import eu.bylucas.family_recipes.authentication.models.RefreshTokens;
import eu.bylucas.family_recipes.authentication.repositories.RefreshTokenRepository;
import eu.bylucas.family_recipes.config.JwtProperties;
import eu.bylucas.family_recipes.security.JwtTokenService;
import eu.bylucas.family_recipes.users.models.UserEntity;
import eu.bylucas.family_recipes.users.repositories.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
  @Mock private UserRepository userRepository;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtTokenService jwtTokenService;
  @Mock private RefreshTokenRepository refreshTokenRepository;
  @Mock private JwtBlacklistService jwtBlacklistService;

  private AuthService authService;

  @BeforeEach
  void setUp() {
    JwtProperties jwtProperties =
        new JwtProperties("secret", "family-recipes", Duration.ofMinutes(15), Duration.ofDays(30));
    authService =
        new AuthService(
            jwtProperties,
            userRepository,
            passwordEncoder,
            jwtTokenService,
            refreshTokenRepository,
            jwtBlacklistService);
  }

  @Test
  void refreshToken_withExpiredToken_deletesItAndThrows() {
    RefreshTokens expired = new RefreshTokens();
    expired.setToken("old-token");
    expired.setExpiryDate(Instant.now().minus(Duration.ofDays(1)));
    when(refreshTokenRepository.findByToken("old-token")).thenReturn(Optional.of(expired));

    assertThatThrownBy(() -> authService.refreshToken(new RefreshTokenRequest("old-token")))
        .isInstanceOf(InvalidRefreshTokenException.class);

    verify(refreshTokenRepository).delete(expired);
    verify(jwtTokenService, never()).generateAccessToken(any());
  }

  @Test
  void refreshToken_withUnknownToken_throws() {
    when(refreshTokenRepository.findByToken("unknown")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> authService.refreshToken(new RefreshTokenRequest("unknown")))
        .isInstanceOf(InvalidRefreshTokenException.class);

    verify(refreshTokenRepository, never()).delete(any());
    verify(jwtTokenService, never()).generateAccessToken(any());
  }

  @Test
  void login_reusesExistingRefreshTokenRow() {
    UserEntity user = new UserEntity();
    user.setId(UUID.randomUUID());
    user.setEmail("user@example.com");
    user.setPasswordHash("hashed");

    RefreshTokens existing = new RefreshTokens();
    existing.setUser(user);
    existing.setToken("old-token");
    existing.setExpiryDate(Instant.now().plus(Duration.ofDays(1)));

    when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("Passw0rd!", "hashed")).thenReturn(true);
    when(refreshTokenRepository.findByUserId(user.getId())).thenReturn(Optional.of(existing));
    when(refreshTokenRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    JWTResponse response = authService.login(new LoginRequest("user@example.com", "Passw0rd!"));

    verify(refreshTokenRepository).save(existing);
    assertThat(existing.getToken()).isNotEqualTo("old-token");
    assertThat(response.refreshToken()).isEqualTo(existing.getToken());
    assertThat(existing.getExpiryDate()).isAfter(Instant.now().plus(Duration.ofDays(29)));
  }

  @Test
  void login_withWrongPassword_throwsAndCreatesNoToken() {
    UserEntity user = new UserEntity();
    user.setId(UUID.randomUUID());
    user.setEmail("user@example.com");
    user.setPasswordHash("hashed");

    when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("wrongP4ss!", "hashed")).thenReturn(false);

    assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "wrongP4ss!")))
        .isInstanceOf(InvalidCredentialsException.class);

    verify(passwordEncoder).matches("wrongP4ss!", "hashed");
    verify(jwtTokenService, never()).generateAccessToken(any());
    verify(refreshTokenRepository, never()).save(any());
  }

  @Test
  void register_withExistingEmail_throwsAndSavesNothing() {
    when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

    assertThatThrownBy(() ->
            authService.register(new RegisterRequest("Test", "taken@example.com", "Passw0rd!")))
        .isInstanceOf(EmailAlreadyUsedException.class);

    verify(passwordEncoder, never()).encode(any());
    verify(userRepository, never()).save(any());
  }
}
