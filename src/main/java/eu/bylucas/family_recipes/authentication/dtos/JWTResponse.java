package eu.bylucas.family_recipes.authentication.dtos;

public record JWTResponse(String accessToken, String email, String refreshToken, String tokenType) {
  public JWTResponse(String accessToken, String email, String refreshToken) {
    this(accessToken, email, refreshToken, "Bearer");
  }
}
