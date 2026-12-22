package eu.bylucas.family_recipes.authentication.exceptions;

public class EmailAlreadyUsedException extends RuntimeException {
  public EmailAlreadyUsedException(String email) {
    super("Email already used");
  }
}
