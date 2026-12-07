package eu.bylucas.family_recipes.authentication.repositories;

import eu.bylucas.family_recipes.authentication.models.JwtBlacklist;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JWTBlacklistRepository extends JpaRepository<JwtBlacklist, UUID> {
  Optional<JwtBlacklist> findByToken(String token);

  boolean existsByToken(String token);
}
