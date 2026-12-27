package eu.bylucas.family_recipes.users.controllers;

import eu.bylucas.family_recipes.users.dtos.UserProfileResponse;
import eu.bylucas.family_recipes.users.services.UserService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  @GetMapping("/api/v1/users/me")
  public UserProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
    return userService.getUserById(UUID.fromString(jwt.getSubject()));
  }
}
