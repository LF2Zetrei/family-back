package eu.bylucas.family_recipes.users.exceptions;

import java.util.UUID;

public class UserNotFoundException extends RuntimeException {
  public UserNotFoundException(UUID id) {
    super("User not found: " + id);
  }

  public UserNotFoundException(String value) {
    super("User not found: " + value);
  }
}
