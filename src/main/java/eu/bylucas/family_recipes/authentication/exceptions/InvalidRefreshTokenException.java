package eu.bylucas.family_recipes.authentication.exceptions;

public class InvalidRefreshTokenException extends RuntimeException {
  public InvalidRefreshTokenException() {
    super("Invalid or expired refresh token");
  }
}
