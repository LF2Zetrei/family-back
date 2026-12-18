package eu.bylucas.family_recipes.users.dtos;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UpdateUserRequest(
    @Size(min = 3, max = 100, message = "Name should be between 3 and 100 characters") String name,
    @Past LocalDate birthday) {}
