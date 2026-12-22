package eu.bylucas.family_recipes.users.dtos;

import eu.bylucas.family_recipes.common.validation.ValidEmail;
import jakarta.validation.constraints.NotBlank;

public record UpdateEmailRequest(@ValidEmail String newEmail, @NotBlank String currentPassword) {}
