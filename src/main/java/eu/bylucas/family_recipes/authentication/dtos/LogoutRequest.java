package eu.bylucas.family_recipes.authentication.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LogoutRequest {
  private String jwt;
  private String refreshToken;

  public LogoutRequest(String jwt) {
    this.jwt = jwt;
  }
}
