package eu.bylucas.family_recipes.users.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
  @NotBlank(message = "Email is required")
  @Size(max = 254)
  @Email(message = "Invalid email format")
  private String email;

  @Column(name = "password_hash", nullable = false)
  @NotBlank(message = "Password is required")
  @ToString.Exclude
  private String passwordHash;

  private LocalDate birthday;

  @Column(length = 100, nullable = false)
  @NotBlank(message = "Name is required")
  private String name;

  @Column(name = "created_at", nullable = false, updatable = false)
  @CreationTimestamp
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  @UpdateTimestamp
  private Instant updatedAt;
}
