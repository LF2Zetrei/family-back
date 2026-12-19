package eu.bylucas.family_recipes.authentication.dtos;

import eu.bylucas.family_recipes.common.validation.ValidEmail;
import eu.bylucas.family_recipes.common.validation.ValidName;
import eu.bylucas.family_recipes.common.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
    @NotBlank @ValidName String name, @ValidEmail String email, @ValidPassword String password) {}
