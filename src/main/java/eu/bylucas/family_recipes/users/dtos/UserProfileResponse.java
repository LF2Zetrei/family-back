package eu.bylucas.family_recipes.users.dtos;

import java.time.LocalDate;
import java.util.UUID;

public record UserProfileResponse(UUID id, String name, String email, LocalDate birthday) {}
