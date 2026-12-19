package eu.bylucas.family_recipes.users.models;

import eu.bylucas.family_recipes.common.validation.ValidEmail;
import eu.bylucas.family_recipes.common.validation.ValidName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "users")
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity {
  @Id @GeneratedValue private UUID id;

  @Column(nullable = false, unique = true, columnDefinition = "citext")
  @ValidEmail
  private String email;

  @Column(name = "password_hash", nullable = false)
  @NotBlank
  @ToString.Exclude
  private String passwordHash;

  private LocalDate birthday;

  @Column(length = 100, nullable = false)
  @NotBlank
  @ValidName
  private String name;

  @Column(name = "created_at", nullable = false, updatable = false)
  @CreationTimestamp
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  @UpdateTimestamp
  private Instant updatedAt;
}
