package eu.bylucas.family_recipes.authentication.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JWTResponse {
  private String accessToken;
  private String email;
  private String refreshToken;

  private String tokenType = "Bearer";

  public JWTResponse(String accessToken, String email, String refreshToken) {
    this.email = email;
    this.accessToken = accessToken;
    this.refreshToken = refreshToken;
  }
}
