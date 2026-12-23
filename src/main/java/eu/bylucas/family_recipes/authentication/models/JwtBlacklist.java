package eu.bylucas.family_recipes.authentication.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "jwt_blacklist")
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class JwtBlacklist {
  @Id @GeneratedValue private UUID id;

  @Column(nullable = false, unique = true, length = 512)
  private String token;

  @Column(nullable = false)
  private Instant blacklistedAt;

  @Column(nullable = false)
  private String reason;

  @Column(name = "expiry_date", nullable = false)
  private Instant expiryDate;
}
