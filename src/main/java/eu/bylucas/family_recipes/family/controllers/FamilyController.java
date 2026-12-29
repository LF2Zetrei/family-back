package eu.bylucas.family_recipes.family.controllers;

import static eu.bylucas.family_recipes.security.JwtUtils.getUserId;

import eu.bylucas.family_recipes.family.dtos.CreateFamilyRequest;
import eu.bylucas.family_recipes.family.dtos.FamilyResponse;
import eu.bylucas.family_recipes.family.services.FamilyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/families")
@RequiredArgsConstructor
public class FamilyController {
  private final FamilyService familyService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public FamilyResponse createFamily(
      @AuthenticationPrincipal Jwt jwt,
      @Valid @RequestBody CreateFamilyRequest createFamilyRequest) {
    return familyService.createFamily(getUserId(jwt), createFamilyRequest);
  }
}
