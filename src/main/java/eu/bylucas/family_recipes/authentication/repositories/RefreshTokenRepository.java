package eu.bylucas.family_recipes.authentication.repositories;

import eu.bylucas.family_recipes.authentication.models.RefreshTokens;
import eu.bylucas.family_recipes.users.models.UserEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshTokens, UUID> {
  Optional<RefreshTokens> findByToken(String token);

  void deleteByUser(UserEntity user);
}
