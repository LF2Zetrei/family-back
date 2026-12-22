package eu.bylucas.family_recipes.authentication.repositories;

import eu.bylucas.family_recipes.authentication.models.RefreshTokens;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshTokens, UUID> {
  Optional<RefreshTokens> findByToken(String token);

  Optional<RefreshTokens> findByUserId(UUID userId);

  void deleteByUserId(UUID userId);
}
