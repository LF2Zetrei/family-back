package eu.bylucas.family_recipes.users.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UpdatePasswordRequest {
  @NotBlank private String currentPassword;

  @NotBlank
  @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
  private String newPassword;
}
