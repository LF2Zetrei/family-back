package eu.bylucas.family_recipes.users.dtos;

import eu.bylucas.family_recipes.common.validation.ValidName;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

public record UpdateUserRequest(@ValidName String name, @Past LocalDate birthday) {}
