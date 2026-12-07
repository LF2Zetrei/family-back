package eu.bylucas.family_recipes.authentication.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RefreshTokenRequest {
  @Email(message = "Email should be valid")
  private String email;

  @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
  private String name;

  @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
  private String password;
}
