package eu.bylucas.family_recipes.users.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UpdateEmailRequest {
  @NotBlank
  @Email(message = "Email shoud be valid")
  private String newEmail;

  @NotBlank private String currentPassword;
}
