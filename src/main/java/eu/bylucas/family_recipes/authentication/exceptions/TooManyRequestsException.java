package eu.bylucas.family_recipes.authentication.exceptions;

import java.time.Duration;
import lombok.Getter;

@Getter
public class TooManyRequestsException extends RuntimeException {
  private final Duration retryAfter;

  public TooManyRequestsException(Duration retryAfter) {
    super("Too many login attempts, try again later");
    this.retryAfter = retryAfter;
  }
}
