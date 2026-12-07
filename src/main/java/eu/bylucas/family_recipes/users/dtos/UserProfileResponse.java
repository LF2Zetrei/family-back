package eu.bylucas.family_recipes.users.dtos;

import java.time.LocalDate;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class UserProfileResponse {
  private UUID id;
  private String name;
  private String email;
  private LocalDate birthday;
}
