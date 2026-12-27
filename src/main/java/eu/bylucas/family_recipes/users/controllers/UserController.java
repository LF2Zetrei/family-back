package eu.bylucas.family_recipes.users.controllers;

import static eu.bylucas.family_recipes.security.JwtUtils.getUserId;

import eu.bylucas.family_recipes.users.dtos.DeleteAccountRequest;
import eu.bylucas.family_recipes.users.dtos.UpdateEmailRequest;
import eu.bylucas.family_recipes.users.dtos.UpdatePasswordRequest;
import eu.bylucas.family_recipes.users.dtos.UpdateUserRequest;
import eu.bylucas.family_recipes.users.dtos.UserProfileResponse;
import eu.bylucas.family_recipes.users.services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  @GetMapping
  public UserProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
    return userService.getUserById(getUserId(jwt));
  }

  @PatchMapping
  public UserProfileResponse updateMe(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateUserRequest updateUserRequest) {
    return userService.updateUserById(getUserId(jwt), updateUserRequest);
  }

  @PutMapping("/password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void updateMyPassword(
      @AuthenticationPrincipal Jwt jwt,
      @Valid @RequestBody UpdatePasswordRequest updatePasswordRequest) {
    userService.updatePasswordById(getUserId(jwt), updatePasswordRequest);
  }

  @PutMapping("/email")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void updateMyEmail(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateEmailRequest updateEmailRequest) {
    userService.updateEmailById(getUserId(jwt), updateEmailRequest);
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteMyAccount(
      @AuthenticationPrincipal Jwt jwt,
      @Valid @RequestBody DeleteAccountRequest deleteAccountRequest) {
    userService.deleteUserById(jwt, deleteAccountRequest);
  }
}
