package eu.bylucas.family_recipes.users.dtos;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateUserRequest {
  @Size(min = 3, max = 100, message = "Name should be between 3 and 50 characters")
  private String name;

  @Past private LocalDate birthday;
}
