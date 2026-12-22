package eu.bylucas.family_recipes.users.dtos;

import eu.bylucas.family_recipes.common.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record UpdatePasswordRequest(
    @NotBlank String currentPassword, @ValidPassword String newPassword) {}
