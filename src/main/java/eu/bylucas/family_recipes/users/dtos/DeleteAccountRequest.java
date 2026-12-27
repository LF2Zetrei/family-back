package eu.bylucas.family_recipes.users.dtos;

import jakarta.validation.constraints.NotBlank;

public record DeleteAccountRequest(@NotBlank String currentPassword) {}
