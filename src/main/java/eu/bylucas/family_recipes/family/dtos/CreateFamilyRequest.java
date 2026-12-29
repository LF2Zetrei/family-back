package eu.bylucas.family_recipes.family.dtos;

import eu.bylucas.family_recipes.common.validation.ValidName;
import jakarta.validation.constraints.NotBlank;

public record CreateFamilyRequest(@NotBlank @ValidName String name) {}
