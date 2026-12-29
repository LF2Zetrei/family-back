package eu.bylucas.family_recipes.family.dtos;

import java.util.UUID;

public record FamilyResponse(UUID id, String name, String joinCode) {}
