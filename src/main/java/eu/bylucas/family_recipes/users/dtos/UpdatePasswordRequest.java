package eu.bylucas.family_recipes.users.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdatePasswordRequest(
    @NotBlank String currentPassword,
    @NotBlank
        @Size(min = 8, max = 100, message = "Password must be at least 6 characters")
        @Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[@$!%*#?&])[A-Za-z\\d@$!%*#?&]{8,}$",
            message =
                "Password must contain at least one alphabetical character, one digit, one"
                    + " special character, and be at least 8 characters long.")
        String newPassword) {}
