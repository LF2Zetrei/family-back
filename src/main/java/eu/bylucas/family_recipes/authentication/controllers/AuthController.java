package eu.bylucas.family_recipes.authentication.controllers;

import eu.bylucas.family_recipes.authentication.dtos.LoginRequest;
import eu.bylucas.family_recipes.authentication.dtos.RefreshTokenRequest;
import eu.bylucas.family_recipes.authentication.dtos.RegisterRequest;
import eu.bylucas.family_recipes.authentication.services.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
  private final AuthService authService;

  @PostMapping("/register")
  public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(
      @Valid @RequestBody LoginRequest loginRequest, HttpServletRequest httpRequest) {
    return ResponseEntity.ok(authService.login(loginRequest, httpRequest.getRemoteAddr()));
  }

  @PostMapping("/refresh")
  public ResponseEntity<?> refresh(@Valid @RequestBody RefreshTokenRequest request) {
    return ResponseEntity.ok(authService.refreshToken(request));
  }

  @PostMapping("/logout")
  public ResponseEntity<?> logout(@AuthenticationPrincipal Jwt jwt) {
    return ResponseEntity.ok(authService.logout(jwt));
  }
}
