package eu.bylucas.family_recipes.authentication.repositories;

import eu.bylucas.family_recipes.authentication.models.JwtBlacklist;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface JWTBlacklistRepository extends JpaRepository<JwtBlacklist, UUID> {
  Optional<JwtBlacklist> findByToken(String token);

  boolean existsByToken(String token);

  @Modifying
  @Query("DELETE FROM JwtBlacklist j WHERE j.expiryDate < :now")
  int deleteExpired(@Param("now") Instant now);
}
