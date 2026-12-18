package eu.bylucas.family_recipes.users.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateEmailRequest(
    @NotBlank @Email(message = "Email should be valid") String newEmail,
    @NotBlank String currentPassword) {}
